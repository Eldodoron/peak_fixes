package com.eldodoron.peakfixes.guard;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.spongepowered.asm.service.MixinService;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure-ASM target verifier that inspects Mixin annotations and target bytecode
 * without loading target classes into the JVM.
 */
public final class AsmTargetVerifier {
    private static final String DESC_SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    private static final String DESC_OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";
    private static final String DESC_INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String DESC_REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String DESC_MODIFY_ARGS = "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;";
    private static final String DESC_MODIFY_CONSTANT = "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;";
    private static final String DESC_MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";

    private static final Set<String> INJECTOR_DESCS = Set.of(
            DESC_INJECT,
            DESC_REDIRECT,
            DESC_MODIFY_ARGS,
            DESC_MODIFY_CONSTANT,
            DESC_MODIFY_VARIABLE
    );

    private static final Map<String, Optional<ClassNode>> CLASS_CACHE = new ConcurrentHashMap<>();

    private AsmTargetVerifier() {}

    public record Result(boolean ok, String reason) {
        private static final Result PASS = new Result(true, "");

        public static Result pass() {
            return PASS;
        }

        public static Result fail(String reason) {
            return new Result(false, reason);
        }
    }

    public static void clearCache() {
        CLASS_CACHE.clear();
    }

    public static Result verify(String targetClassName, String mixinClassName, List<String> extraRequiredClasses) {
        try {
            ClassNode targetNode = loadClassNode(targetClassName);
            if (targetNode == null) {
                return Result.fail("target class '" + targetClassName + "' not found");
            }

            ClassNode mixinNode = loadClassNode(mixinClassName);
            if (mixinNode == null) {
                return Result.fail("mixin class '" + mixinClassName + "' not found");
            }

            if (extraRequiredClasses != null) {
                for (String extra : extraRequiredClasses) {
                    if (loadClassNode(extra) == null) {
                        return Result.fail("missing helper class '" + extra + "'");
                    }
                }
            }

            if (mixinNode.fields != null) {
                for (FieldNode field : mixinNode.fields) {
                    AnnotationNode shadow = findAnnotation(field.visibleAnnotations, field.invisibleAnnotations, DESC_SHADOW);
                    if (shadow == null) {
                        continue;
                    }
                    String targetName = resolveShadowName(field.name, shadow);
                    if (!hasFieldInHierarchy(targetNode, targetName, field.desc, shadow)) {
                        return Result.fail("missing @Shadow field '" + targetName + " " + field.desc + "' on " + targetClassName);
                    }
                }
            }

            if (mixinNode.methods != null) {
                for (MethodNode method : mixinNode.methods) {
                    AnnotationNode shadow = findAnnotation(method.visibleAnnotations, method.invisibleAnnotations, DESC_SHADOW);
                    if (shadow != null) {
                        String targetName = resolveShadowName(method.name, shadow);
                        if (!hasMethodInHierarchy(targetNode, targetName, method.desc, shadow)) {
                            return Result.fail("missing @Shadow method '" + targetName + method.desc + "' on " + targetClassName);
                        }
                        continue;
                    }

                    AnnotationNode overwrite = findAnnotation(method.visibleAnnotations, method.invisibleAnnotations, DESC_OVERWRITE);
                    if (overwrite != null) {
                        if (findExactMethod(targetNode, method.name, method.desc) == null) {
                            return Result.fail("missing @Overwrite method '" + method.name + method.desc + "' on " + targetClassName);
                        }
                        continue;
                    }

                    List<AnnotationNode> injectors = findAnnotations(method.visibleAnnotations, method.invisibleAnnotations, INJECTOR_DESCS);
                    for (AnnotationNode inj : injectors) {
                        Result r = verifyInjector(targetClassName, targetNode, inj);
                        if (!r.ok()) {
                            return r;
                        }
                    }
                }
            }

            return Result.pass();
        } catch (Throwable t) {
            return Result.fail("ASM verification error: " + t.getMessage());
        }
    }

    private static Result verifyInjector(String targetClassName, ClassNode targetNode, AnnotationNode inj) {
        List<String> methodRefs = getStringList(inj, "method");
        if (methodRefs.isEmpty()) {
            return Result.pass();
        }

        List<MethodNode> allMatched = new ArrayList<>();
        for (String ref : methodRefs) {
            List<MethodNode> matched = findMatchingMethods(targetNode, ref);
            if (matched.isEmpty()) {
                return Result.fail("missing target method '" + ref + "' on " + targetClassName);
            }
            allMatched.addAll(matched);
        }

        List<AnnotationNode> atNodes = getAnnotationList(inj, "at");
        for (AnnotationNode at : atNodes) {
            String value = getString(at, "value");
            String target = getString(at, "target");
            if (value == null || target == null || target.isEmpty()) {
                continue;
            }
            if ("INVOKE".equals(value)) {
                InvokeTarget parsed = parseInvokeTarget(target);
                if (parsed != null && !containsInvoke(allMatched, parsed)) {
                    return Result.fail("missing INVOKE target '" + target + "' in " + methodRefs);
                }
            } else if ("NEW".equals(value)) {
                String owner = parseNewTargetOwner(target);
                if (owner != null && !containsNew(allMatched, owner)) {
                    return Result.fail("missing NEW target '" + target + "' in " + methodRefs);
                }
            }
        }

        if (DESC_MODIFY_CONSTANT.equals(inj.desc)) {
            List<AnnotationNode> constNodes = getAnnotationList(inj, "constant");
            for (AnnotationNode c : constNodes) {
                Object expected = getExplicitConstant(c);
                if (expected != null && !containsConstant(allMatched, expected)) {
                    return Result.fail("missing constant " + expected + " in " + methodRefs);
                }
            }
        }

        return Result.pass();
    }

    private static boolean hasFieldInHierarchy(ClassNode start, String name, String desc, AnnotationNode shadow) {
        List<String> candidates = new ArrayList<>();
        candidates.add(name);
        candidates.addAll(getStringList(shadow, "aliases"));

        ClassNode current = start;
        Set<String> visited = new HashSet<>();
        while (current != null && visited.add(current.name)) {
            if (current.fields != null) {
                for (FieldNode f : current.fields) {
                    if (f.desc.equals(desc) && candidates.contains(f.name)) {
                        return true;
                    }
                }
            }
            if (current.superName == null || "java/lang/Object".equals(current.superName)) {
                break;
            }
            current = loadClassNode(current.superName.replace('/', '.'));
        }
        return false;
    }

    private static boolean hasMethodInHierarchy(ClassNode start, String name, String desc, AnnotationNode shadow) {
        List<String> candidates = new ArrayList<>();
        candidates.add(name);
        candidates.addAll(getStringList(shadow, "aliases"));

        Deque<ClassNode> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            ClassNode current = queue.poll();
            if (current == null || !visited.add(current.name)) {
                continue;
            }
            if (current.methods != null) {
                for (MethodNode m : current.methods) {
                    if (m.desc.equals(desc) && candidates.contains(m.name)) {
                        return true;
                    }
                }
            }
            if (current.superName != null && !"java/lang/Object".equals(current.superName)) {
                ClassNode sup = loadClassNode(current.superName.replace('/', '.'));
                if (sup != null) {
                    queue.add(sup);
                }
            }
            if (current.interfaces != null) {
                for (String iface : current.interfaces) {
                    ClassNode ifaceNode = loadClassNode(iface.replace('/', '.'));
                    if (ifaceNode != null) {
                        queue.add(ifaceNode);
                    }
                }
            }
        }
        return false;
    }

    private static MethodNode findExactMethod(ClassNode node, String name, String desc) {
        if (node.methods == null) {
            return null;
        }
        for (MethodNode m : node.methods) {
            if (m.name.equals(name) && m.desc.equals(desc)) {
                return m;
            }
        }
        return null;
    }

    private static List<MethodNode> findMatchingMethods(ClassNode node, String ref) {
        List<MethodNode> matched = new ArrayList<>();
        if (node.methods == null) {
            return matched;
        }
        String trimmed = ref.trim();
        int paren = trimmed.indexOf('(');
        if (paren >= 0) {
            String targetName = trimmed.substring(0, paren);
            String targetDesc = trimmed.substring(paren);
            for (MethodNode m : node.methods) {
                if (m.name.equals(targetName) && m.desc.equals(targetDesc)) {
                    matched.add(m);
                }
            }
        } else {
            for (MethodNode m : node.methods) {
                if (m.name.equals(trimmed)) {
                    matched.add(m);
                }
            }
        }
        return matched;
    }

    private record InvokeTarget(String owner, String name, String desc) {}

    private static InvokeTarget parseInvokeTarget(String raw) {
        String s = raw.trim();
        int semi = s.indexOf(';');
        if (semi < 0) {
            return null;
        }
        String ownerPart = s.substring(0, semi);
        if (ownerPart.startsWith("L")) {
            ownerPart = ownerPart.substring(1);
        }
        String owner = ownerPart.replace('.', '/');
        String rest = s.substring(semi + 1);
        int paren = rest.indexOf('(');
        if (paren < 0) {
            return null;
        }
        String name = rest.substring(0, paren);
        String desc = rest.substring(paren);
        return new InvokeTarget(owner, name, desc);
    }

    private static String parseNewTargetOwner(String raw) {
        String s = raw.trim();
        if (s.startsWith("(")) {
            int retStart = s.indexOf(")L");
            int retEnd = s.lastIndexOf(';');
            if (retStart >= 0 && retEnd > retStart + 2) {
                return s.substring(retStart + 2, retEnd).replace('.', '/');
            }
            return null;
        }
        if (s.startsWith("L") && s.endsWith(";")) {
            s = s.substring(1, s.length() - 1);
        }
        return s.replace('.', '/');
    }

    private static boolean containsInvoke(List<MethodNode> methods, InvokeTarget target) {
        for (MethodNode m : methods) {
            if (m.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode mi
                        && mi.owner.equals(target.owner)
                        && mi.name.equals(target.name)
                        && mi.desc.equals(target.desc)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsNew(List<MethodNode> methods, String owner) {
        for (MethodNode m : methods) {
            if (m.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof TypeInsnNode ti && ti.getOpcode() == Opcodes.NEW && ti.desc.equals(owner)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Object getExplicitConstant(AnnotationNode c) {
        if (c.values == null) {
            return null;
        }
        for (int i = 0; i + 1 < c.values.size(); i += 2) {
            String key = String.valueOf(c.values.get(i));
            Object val = c.values.get(i + 1);
            switch (key) {
                case "intValue", "longValue", "floatValue", "doubleValue", "stringValue" -> {
                    return val;
                }
                default -> {}
            }
        }
        return null;
    }

    private static boolean containsConstant(List<MethodNode> methods, Object expected) {
        for (MethodNode m : methods) {
            if (m.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof LdcInsnNode ldc && Objects.equals(ldc.cst, expected)) {
                    return true;
                }
                if (expected instanceof Integer iv) {
                    int target = iv;
                    int op = insn.getOpcode();
                    if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5 && (op - Opcodes.ICONST_0) == target) {
                        return true;
                    }
                    if (insn instanceof IntInsnNode ii && (op == Opcodes.BIPUSH || op == Opcodes.SIPUSH) && ii.operand == target) {
                        return true;
                    }
                } else if (expected instanceof Long lv) {
                    int op = insn.getOpcode();
                    if (op == Opcodes.LCONST_0 && lv == 0L) {
                        return true;
                    }
                    if (op == Opcodes.LCONST_1 && lv == 1L) {
                        return true;
                    }
                } else if (expected instanceof Float fv) {
                    int op = insn.getOpcode();
                    if (op == Opcodes.FCONST_0 && fv == 0.0f) {
                        return true;
                    }
                    if (op == Opcodes.FCONST_1 && fv == 1.0f) {
                        return true;
                    }
                    if (op == Opcodes.FCONST_2 && fv == 2.0f) {
                        return true;
                    }
                } else if (expected instanceof Double dv) {
                    int op = insn.getOpcode();
                    if (op == Opcodes.DCONST_0 && dv == 0.0d) {
                        return true;
                    }
                    if (op == Opcodes.DCONST_1 && dv == 1.0d) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static ClassNode loadClassNode(String className) {
        return CLASS_CACHE.computeIfAbsent(className, name -> {
            try {
                ClassNode node = MixinService.getService().getBytecodeProvider().getClassNode(name);
                return Optional.ofNullable(node);
            } catch (Exception e) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    private static String resolveShadowName(String fieldOrMethodName, AnnotationNode shadow) {
        String prefix = getString(shadow, "prefix");
        if (prefix == null) {
            prefix = "shadow$";
        }
        if (!prefix.isEmpty() && fieldOrMethodName.startsWith(prefix)) {
            return fieldOrMethodName.substring(prefix.length());
        }
        return fieldOrMethodName;
    }

    private static AnnotationNode findAnnotation(List<AnnotationNode> vis, List<AnnotationNode> invis, String desc) {
        AnnotationNode found = searchAnnotationList(vis, desc);
        return found != null ? found : searchAnnotationList(invis, desc);
    }

    private static AnnotationNode searchAnnotationList(List<AnnotationNode> list, String desc) {
        if (list == null) {
            return null;
        }
        for (AnnotationNode node : list) {
            if (desc.equals(node.desc)) {
                return node;
            }
        }
        return null;
    }

    private static List<AnnotationNode> findAnnotations(List<AnnotationNode> vis, List<AnnotationNode> invis, Set<String> descs) {
        List<AnnotationNode> out = new ArrayList<>();
        if (vis != null) {
            for (AnnotationNode node : vis) {
                if (descs.contains(node.desc)) {
                    out.add(node);
                }
            }
        }
        if (invis != null) {
            for (AnnotationNode node : invis) {
                if (descs.contains(node.desc)) {
                    out.add(node);
                }
            }
        }
        return out;
    }

    private static Object getValue(AnnotationNode node, String key) {
        if (node == null || node.values == null) {
            return null;
        }
        for (int i = 0; i + 1 < node.values.size(); i += 2) {
            if (key.equals(node.values.get(i))) {
                return node.values.get(i + 1);
            }
        }
        return null;
    }

    private static String getString(AnnotationNode node, String key) {
        Object val = getValue(node, key);
        return val instanceof String s ? s : null;
    }

    private static List<String> getStringList(AnnotationNode node, String key) {
        Object val = getValue(node, key);
        if (val instanceof String s) {
            return List.of(s);
        }
        if (val instanceof List<?> raw) {
            List<String> out = new ArrayList<>(raw.size());
            for (Object item : raw) {
                if (item instanceof String s) {
                    out.add(s);
                }
            }
            return out;
        }
        return Collections.emptyList();
    }

    private static List<AnnotationNode> getAnnotationList(AnnotationNode node, String key) {
        Object val = getValue(node, key);
        if (val instanceof AnnotationNode an) {
            return List.of(an);
        }
        if (val instanceof List<?> raw) {
            List<AnnotationNode> out = new ArrayList<>(raw.size());
            for (Object item : raw) {
                if (item instanceof AnnotationNode an) {
                    out.add(an);
                }
            }
            return out;
        }
        return Collections.emptyList();
    }
}
