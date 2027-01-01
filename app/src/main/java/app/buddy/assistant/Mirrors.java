package app.buddy.assistant;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;

import java.io.File;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

/**
 * Where Buddy's Linux downloads from (Settings → Agents and models → Download server). By default Alpine's own server
 * and npm's, which answer from near the user almost everywhere. Not everywhere: in mainland China they are slow or
 * blocked, Iran's link abroad has been mostly cut since early 2026, and Russia has had outages of the network Alpine's
 * server is on; the public DNS servers Buddy's Linux asks fail in the same places. So a server in the country can be
 * chosen, or any other by its address.
 *
 * A mirror serves the same Alpine files: the system image is still checked against its SHA-256, and apk checks every
 * package's signature, so the mirror need not be trusted for those. What npm installs (Codex, OpenCode) comes from
 * the mirror's npm registry where one is named, and there the registry itself vouches for the packages. Buddy's Linux
 * then asks the phone's own DNS servers first.
 *
 * With one in mainland China, the models for this phone come from ModelScope where it has the same files (modelScope).
 *
 * The ones offered were tested from outside (2026-11-15): each serves the image with the right SHA-256, the v3.24
 * and edge indexes; the npm mirrors gave the same versions and integrity hashes as npm's own for Codex and OpenCode.
 */
final class Mirrors {
    static final String DEFAULT = "https://dl-cdn.alpinelinux.org/alpine", CUSTOM = "custom";
    static final String DNS_MARKER = "# mahdi-dns\n";
    /** Public Alpine mirrors tried in order when the configured server fails DNS or network checks. */
    static final String[] FALLBACK_ALPINE = {
            DEFAULT,
            "https://mirrors.edge.kernel.org/alpine",
            "https://mirrors.ustc.edu.cn/alpine",
            "https://mirrors.aliyun.com/alpine",
            "https://mirror.yandex.ru/mirrors/alpine",
    };
    private static final String NPM_CN = "https://registry.npmmirror.com/", DNS_CN = "223.5.5.5 119.29.29.29";

    /** One server: region is a string resource (0: none), npm a registry address ("": npm's own), dns extra servers. */
    static final class M {
        final String id, name, alpine, npm, dns;
        final int region;

        M(String id, String name, int region, String alpine, String npm, String dns) {
            this.id = id;
            this.name = name;
            this.region = region;
            this.alpine = alpine;
            this.npm = npm;
            this.dns = dns;
        }
    }

    /** The default first, then the mirrors offered (the user's own, "custom", is made from what they entered). */
    static final M[] ALL = {
            new M("", "", 0, DEFAULT, "", ""),
            new M("ustc", "USTC", R.string.setup_mirror_china, "https://mirrors.ustc.edu.cn/alpine", NPM_CN, DNS_CN),
            new M("tuna", "TUNA", R.string.setup_mirror_china, "https://mirrors.tuna.tsinghua.edu.cn/alpine", NPM_CN, DNS_CN),
            new M("aliyun", "Aliyun", R.string.setup_mirror_china, "https://mirrors.aliyun.com/alpine", NPM_CN, DNS_CN),
            new M("yandex", "Yandex", R.string.setup_mirror_russia, "https://mirror.yandex.ru/mirrors/alpine", "", "77.88.8.8"),
            new M("mobinhost", "Mobinhost", R.string.setup_mirror_iran, "https://mirror.mobinhost.com/alpine",
                    "https://mirror.abrha.net/repository/npm/", ""),
    };

    private Mirrors() {
    }

    /** The server in use. */
    static M current(Context c) {
        String id = Prefs.mirror(c);
        if (CUSTOM.equals(id)) {
            String a = Prefs.mirrorCustom(c, false);
            if (!a.isEmpty()) {
                String npm = npm(Prefs.mirrorCustom(c, true)); // (one saved with http:// before 3.1.0: npm's own instead)
                return new M(CUSTOM, "", 0, a, npm == null ? "" : npm, "");
            }
        }
        for (M m : ALL) if (m.id.equals(id)) return m;
        return ALL[0];
    }

    static boolean on(Context c) {
        return !current(c).id.isEmpty();
    }

    /** Does it stand for mainland China, where Hugging Face can't be reached? The models come from ModelScope first then. */
    static boolean modelScope(Context c) {
        return current(c).region == R.string.setup_mirror_china;
    }

    /** What says that a model comes from Hugging Face, with where it comes from now added when that is ModelScope. */
    static String source(Context c, String said) {
        return modelScope(c) ? said + " " + c.getString(R.string.setup_mirror_models) : said;
    }

    /** The Alpine address to download from, without a slash at its end. */
    static String alpine(Context c) {
        return current(c).alpine;
    }

    /** An address the user typed, tidied (no slash at its end), or null when it isn't one. */
    static String address(String typed) {
        String t = typed == null ? "" : typed.trim();
        while (t.endsWith("/")) t = t.substring(0, t.length() - 1);
        return t.matches("https?://[A-Za-z0-9.\\-]+(:\\d+)?(/[A-Za-z0-9._~/\\-]*)?") ? t : null;
    }

    /** An npm registry the user typed, "" for none, null when it can't be one: https only, as nothing else vouches for npm's packages. */
    static String npm(String typed) {
        if (typed == null || typed.trim().isEmpty()) return "";
        String a = address(typed);
        return a == null || !a.startsWith("https://") ? null : a + "/";
    }

    /**
     * Makes Buddy's Linux (if installed) use the chosen server: apk's list of repositories, npm's registry and the DNS
     * servers. Cheap when nothing changes; called before installs and each time the helper is synced, since the
     * phone's DNS servers change with the network.
     */
    static synchronized void apply(Context c) {
        File root = Linux.root(c);
        if (!Linux.installed(c)) return;
        try {
            M m = current(c);
            // (any of these files may be a link of the user's to another one in Linux)
            String repos = LinuxPath.followed(root, "etc/apk/repositories"), was = read(root, repos);
            if (!was.isEmpty()) {
                // each line is "[@tag ]<address>/<v3.24 or edge>/<main, community or testing>": the address changes
                String now = was.replaceAll("(?m)^(@\\S+\\s+)?\\S+?/(v\\d+\\.\\d+|edge)/(main|community|testing)[ \\t]*$",
                        "$1" + java.util.regex.Matcher.quoteReplacement(m.alpine) + "/$2/$3");
                if (!now.equals(was)) LinuxPath.write(root, repos, now, 0644);
            }
            // npm's registry: only a line Buddy wrote itself is taken out again
            String npmrc = LinuxPath.followed(root, "root/.npmrc"), rc = read(root, npmrc), ours = Prefs.mirrorNpm(c);
            String line = m.npm.isEmpty() ? "" : "registry=" + m.npm;
            if (!ours.equals(line)) {
                if (!ours.isEmpty()) rc = ("\n" + rc).replace("\n" + ours + "\n", "\n").substring(1);
                if (!line.isEmpty()) rc += (rc.isEmpty() || rc.endsWith("\n") ? "" : "\n") + line + "\n";
                LinuxPath.write(root, npmrc, rc, 0600); // (it can hold a sign-in)
                Prefs.setMirrorNpm(c, line);
            }
            // the DNS servers: always prepend the phone's own live IPv4 DNS servers (even on default mirror!),
            // capping at 3 nameservers because musl ignores any entries beyond the 3rd. Keep user-edited files untouched.
            String resolv = LinuxPath.followed(root, "etc/resolv.conf"), has = read(root, resolv), mine = Prefs.mirrorDns(c);
            String dns = buildDns(c, m);
            boolean oursResolv = has.isEmpty() || has.equals(Linux.DNS) || has.equals(mine) || has.startsWith(DNS_MARKER);
            if (oursResolv && !dns.equals(has)) {
                LinuxPath.write(root, resolv, dns, 0644);
                Prefs.setMirrorDns(c, dns);
            }
        } catch (Exception e) {
            android.util.Log.w("Buddy", "download server not applied", e);
        }
    }

    /** Builds a musl-safe resolv.conf (max 3 nameservers): phone DNS first, then mirror DNS, then public fallbacks. */
    static String buildDns(Context c, M m) {
        java.util.LinkedHashSet<String> servers = new java.util.LinkedHashSet<>();
        addPhoneDns(c, servers);
        if (m != null && m.dns != null) {
            for (String s : m.dns.split(" ")) {
                if (!s.isEmpty() && servers.size() < 3) servers.add(s);
            }
        }
        for (String s : new String[]{"8.8.8.8", "1.1.1.1", "9.9.9.9"}) {
            if (servers.size() < 3) servers.add(s);
        }
        StringBuilder b = new StringBuilder(DNS_MARKER).append("options timeout:2 attempts:2\n");
        for (String s : servers) b.append("nameserver ").append(s).append('\n');
        return b.toString();
    }

    /** Adds the network's own IPv4 DNS servers (checks active network, then all connected networks on VPN/dual-SIM). */
    private static void addPhoneDns(Context c, java.util.LinkedHashSet<String> into) {
        try {
            ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
            if (cm == null) return;
            android.net.Network active = cm.getActiveNetwork();
            if (active != null) collectDns(cm.getLinkProperties(active), into);
            if (into.isEmpty()) {
                for (android.net.Network net : cm.getAllNetworks()) {
                    collectDns(cm.getLinkProperties(net), into);
                    if (into.size() >= 3) break;
                }
            }
        } catch (Exception ignored) { // no network right now: fall back to public DNS
        }
    }

    private static void collectDns(LinkProperties lp, java.util.LinkedHashSet<String> into) {
        if (lp == null) return;
        for (InetAddress a : lp.getDnsServers()) {
            if (a instanceof Inet4Address && !a.isLoopbackAddress() && into.size() < 3) {
                into.add(a.getHostAddress());
            }
        }
    }

    /** The file's text, "" when there is none. */
    private static String read(File root, String path) throws java.io.IOException {
        try {
            return new String(LinuxPath.read(root, path, Integer.MAX_VALUE), StandardCharsets.UTF_8);
        } catch (java.io.FileNotFoundException e) {
            return "";
        }
    }
}
