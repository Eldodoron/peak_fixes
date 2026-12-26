package com.eldodoron.peakfixes.guard;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Lightweight version-range parser and comparator supporting SemVer, Maven-style
 * bounds, and common Minecraft mod version strings (e.g. {@code 3.2c}, {@code 1.0m},
 * {@code 1.21.1-1.5.53.2551}, {@code 2.0.2+1.21.1-neoforge}, {@code 1.70.2-1.21.1}).
 */
public final class ModVersionRange {
    private static final Pattern LEADING_MC_PREFIX = Pattern.compile("(?i)^(mc)?1\\.(1[6-9]|2\\d)(\\.\\d+)?[-_]");
    private static final Pattern TRAILING_MC_SUFFIX = Pattern.compile("(?i)[-_](mc)?1\\.(1[6-9]|2\\d)(\\.\\d+)?(?:[-_].*)?$");
    private static final Pattern TRAILING_LOADER_SUFFIX = Pattern.compile("(?i)[-_](neoforge|forge|fabric|quilt).*$");

    private static final Set<String> PRERELEASE_TAGS = Set.of(
            "alpha", "a", "beta", "b", "rc", "pre", "prerelease", "snapshot", "dev"
    );

    private static final ModVersionRange ANY = new ModVersionRange("*", null, false, null, false);

    private final String spec;
    private final String minVersion;
    private final boolean minInclusive;
    private final String maxVersion;
    private final boolean maxInclusive;

    private ModVersionRange(String spec, String minVersion, boolean minInclusive, String maxVersion, boolean maxInclusive) {
        this.spec = spec;
        this.minVersion = minVersion;
        this.minInclusive = minInclusive;
        this.maxVersion = maxVersion;
        this.maxInclusive = maxInclusive;
    }

    public static ModVersionRange any() {
        return ANY;
    }

    public static ModVersionRange below(String maxExclusive) {
        Objects.requireNonNull(maxExclusive, "maxExclusive");
        return new ModVersionRange("(," + maxExclusive + ")", null, false, maxExclusive, false);
    }

    public static ModVersionRange atMost(String maxInclusive) {
        Objects.requireNonNull(maxInclusive, "maxInclusive");
        return new ModVersionRange("(," + maxInclusive + "]", null, false, maxInclusive, true);
    }

    public static ModVersionRange atLeast(String minInclusive) {
        Objects.requireNonNull(minInclusive, "minInclusive");
        return new ModVersionRange("[" + minInclusive + ",)", minInclusive, true, null, false);
    }

    public static ModVersionRange between(String minInclusive, String maxExclusive) {
        Objects.requireNonNull(minInclusive, "minInclusive");
        Objects.requireNonNull(maxExclusive, "maxExclusive");
        return new ModVersionRange("[" + minInclusive + "," + maxExclusive + ")", minInclusive, true, maxExclusive, false);
    }

    public static ModVersionRange exact(String version) {
        Objects.requireNonNull(version, "version");
        return new ModVersionRange("[" + version + "]", version, true, version, true);
    }

    public static ModVersionRange parse(String rawSpec) {
        if (rawSpec == null) {
            return ANY;
        }
        String trimmed = rawSpec.trim();
        if (trimmed.isEmpty() || "*".equals(trimmed)) {
            return ANY;
        }
        char first = trimmed.charAt(0);
        char last = trimmed.charAt(trimmed.length() - 1);
        boolean bracketed = (first == '[' || first == '(') && (last == ']' || last == ')');
        if (!bracketed) {
            return exact(trimmed);
        }
        boolean minInc = first == '[';
        boolean maxInc = last == ']';
        String inner = trimmed.substring(1, trimmed.length() - 1).trim();
        int comma = inner.indexOf(',');
        if (comma < 0) {
            if (minInc && maxInc && !inner.isEmpty()) {
                return exact(inner);
            }
            throw new IllegalArgumentException("Invalid version range spec: " + rawSpec);
        }
        String minPart = inner.substring(0, comma).trim();
        String maxPart = inner.substring(comma + 1).trim();
        String min = minPart.isEmpty() ? null : minPart;
        String max = maxPart.isEmpty() ? null : maxPart;
        if (min == null && max == null) {
            return ANY;
        }
        return new ModVersionRange(trimmed, min, minInc, max, maxInc);
    }

    public String spec() {
        return this.spec;
    }

    public boolean isUnbounded() {
        return this.minVersion == null && this.maxVersion == null;
    }

    public boolean matches(String installedVersion, boolean isMinecraft) {
        if (isUnbounded()) {
            return true;
        }
        if (installedVersion == null || installedVersion.isBlank()) {
            return false;
        }
        String normalizedInstalled = normalize(installedVersion, isMinecraft);
        if (this.minVersion != null) {
            String normalizedMin = normalize(this.minVersion, isMinecraft);
            int cmp = compareNormalized(normalizedInstalled, normalizedMin);
            if (this.minInclusive ? cmp < 0 : cmp <= 0) {
                return false;
            }
        }
        if (this.maxVersion != null) {
            String normalizedMax = normalize(this.maxVersion, isMinecraft);
            int cmp = compareNormalized(normalizedInstalled, normalizedMax);
            if (this.maxInclusive ? cmp > 0 : cmp >= 0) {
                return false;
            }
        }
        return true;
    }

    public boolean matchesExactVersion(String installedVersion, String testedVersion, boolean isMinecraft) {
        if (installedVersion == null || testedVersion == null) {
            return false;
        }
        return normalize(installedVersion, isMinecraft).equalsIgnoreCase(normalize(testedVersion, isMinecraft));
    }

    public static String normalize(String raw, boolean isMinecraft) {
        String s = raw.trim();
        int plus = s.indexOf('+');
        if (plus >= 0) {
            s = s.substring(0, plus);
        }
        if (!isMinecraft) {
            String stripped = LEADING_MC_PREFIX.matcher(s).replaceFirst("");
            if (!stripped.isEmpty()) {
                s = stripped;
            }
            stripped = TRAILING_MC_SUFFIX.matcher(s).replaceFirst("");
            if (!stripped.isEmpty()) {
                s = stripped;
            }
            stripped = TRAILING_LOADER_SUFFIX.matcher(s).replaceFirst("");
            if (!stripped.isEmpty()) {
                s = stripped;
            }
        }
        return s.trim();
    }

    public static int compareVersions(String a, String b, boolean isMinecraft) {
        return compareNormalized(normalize(a, isMinecraft), normalize(b, isMinecraft));
    }

    public static int compareNormalized(String a, String b) {
        List<Token> ta = tokenize(a);
        List<Token> tb = tokenize(b);
        int max = Math.max(ta.size(), tb.size());
        for (int i = 0; i < max; i++) {
            Token x = i < ta.size() ? ta.get(i) : null;
            Token y = i < tb.size() ? tb.get(i) : null;
            if (x == null && y == null) {
                return 0;
            }
            if (x == null) {
                return -compareAgainstMissing(y);
            }
            if (y == null) {
                return compareAgainstMissing(x);
            }
            if (x.numeric && y.numeric) {
                int cmp = compareUnsignedNumeric(x.text, y.text);
                if (cmp != 0) {
                    return cmp;
                }
            } else if (!x.numeric && !y.numeric) {
                int cmp = compareAlphaTokens(x, y);
                if (cmp != 0) {
                    return cmp;
                }
            } else {
                // Numeric segment sorts above a prerelease tag, and below a release patch suffix.
                if (x.numeric) {
                    return y.isPrerelease() ? 1 : -1;
                }
                return x.isPrerelease() ? -1 : 1;
            }
        }
        return 0;
    }

    private static int compareAgainstMissing(Token present) {
        if (present.numeric) {
            return isZero(present.text) ? 0 : 1;
        }
        return present.isPrerelease() ? -1 : 1;
    }

    private static int compareAlphaTokens(Token a, Token b) {
        boolean pa = a.isPrerelease();
        boolean pb = b.isPrerelease();
        if (pa != pb) {
            return pa ? -1 : 1;
        }
        if (pa) {
            int ra = prereleaseRank(a.text);
            int rb = prereleaseRank(b.text);
            if (ra != rb) {
                return Integer.compare(ra, rb);
            }
        }
        return a.text.compareTo(b.text);
    }

    private static int prereleaseRank(String lower) {
        return switch (lower) {
            case "dev" -> 0;
            case "snapshot" -> 1;
            case "alpha", "a" -> 2;
            case "beta", "b" -> 3;
            case "pre", "prerelease" -> 4;
            case "rc" -> 5;
            default -> 6;
        };
    }

    private static boolean isZero(String digits) {
        for (int i = 0; i < digits.length(); i++) {
            if (digits.charAt(i) != '0') {
                return false;
            }
        }
        return true;
    }

    private static int compareUnsignedNumeric(String a, String b) {
        String sa = stripLeadingZeros(a);
        String sb = stripLeadingZeros(b);
        if (sa.length() != sb.length()) {
            return Integer.compare(sa.length(), sb.length());
        }
        return sa.compareTo(sb);
    }

    private static String stripLeadingZeros(String digits) {
        int i = 0;
        while (i < digits.length() - 1 && digits.charAt(i) == '0') {
            i++;
        }
        return digits.substring(i);
    }

    private static List<Token> tokenize(String s) {
        List<Token> tokens = new ArrayList<>();
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '.' || c == '-' || c == '_' || c == ' ') {
                i++;
                continue;
            }
            if (Character.isDigit(c)) {
                int start = i;
                while (i < n && Character.isDigit(s.charAt(i))) {
                    i++;
                }
                tokens.add(new Token(s.substring(start, i), true, false));
            } else if (Character.isLetter(c)) {
                boolean hadSeparator = i > 0 && (s.charAt(i - 1) == '-' || s.charAt(i - 1) == '_' || s.charAt(i - 1) == '.');
                int start = i;
                while (i < n && Character.isLetter(s.charAt(i))) {
                    i++;
                }
                String lower = s.substring(start, i).toLowerCase(Locale.ROOT);
                // Single letters like "3.2b" or "3.2c" attached directly to a digit are patch suffixes, not alpha/beta tags.
                boolean prerelease = PRERELEASE_TAGS.contains(lower) && (lower.length() > 1 || hadSeparator);
                tokens.add(new Token(lower, false, prerelease));
            } else {
                i++;
            }
        }
        return tokens;
    }

    public static boolean isLoadedModInRange(String modId, ModVersionRange range) {
        ModList modList = ModList.get();
        if (modList == null) {
            return false;
        }
        Optional<? extends ModContainer> container = modList.getModContainerById(modId);
        if (container.isEmpty()) {
            return false;
        }
        String version = container.get().getModInfo().getVersion().toString();
        return range.matches(version, "minecraft".equals(modId));
    }

    public static String getLoadedModVersion(String modId) {
        ModList modList = ModList.get();
        if (modList == null) {
            return null;
        }
        Optional<? extends ModContainer> container = modList.getModContainerById(modId);
        return container.map(c -> c.getModInfo().getVersion().toString()).orElse(null);
    }

    @Override
    public String toString() {
        return this.spec;
    }

    private record Token(String text, boolean numeric, boolean prerelease) {
        boolean isPrerelease() {
            return !this.numeric && this.prerelease;
        }
    }
}
