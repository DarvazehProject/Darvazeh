package org.darvazeh.app;

import java.util.ArrayList;
import java.util.List;

/** Advanced-settings field definitions, mirroring every Aether core option (cli.rs USAGE). */
public final class SettingsDef {
    public static final int TEXT = 0, SWITCH = 1, CHOICE = 2;

    public static final class Field {
        public final String key, env, fa, en;
        public final int type;
        public final String[] choices; // value,labelFa,labelEn triples flattened, may be null
        public String onValue = "1", offValue = null;

        Field(String key, String env, int type, String fa, String en, String[] choices) {
            this.key = key; this.env = env; this.type = type;
            this.fa = fa; this.en = en; this.choices = choices;
        }
        Field off(String v) { offValue = v; return this; }
        Field on(String v) { onValue = v; return this; }
    }

    public static final class Category {
        public final String fa, en;
        public final List<Field> fields = new ArrayList<>();
        Category(String fa, String en) { this.fa = fa; this.en = en; }
        Category add(Field f) { fields.add(f); return this; }
    }

    private static Field text(String k, String env, String fa, String en) {
        return new Field(k, env, TEXT, fa, en, null);
    }
    private static Field sw(String k, String env, String fa, String en) {
        return new Field(k, env, SWITCH, fa, en, null);
    }
    private static Field choice(String k, String env, String fa, String en, String... triples) {
        return new Field(k, env, CHOICE, fa, en, triples);
    }
    private static String[] auto() { return new String[]{"", "پیش‌فرض", "Default"}; }

    public static List<Category> categories() {
        List<Category> cats = new ArrayList<>();

        // ---- Connection & protocol (scan, psiphon, tor, nat64 live here) ----
        Category conn = new Category("اتصال و پروتکل", "Connection & protocol");
        conn.add(choice("protocol", "AETHER_PROTOCOL", "پروتکل", "Protocol",
            "", "پیش‌فرض (MASQUE)", "Default (MASQUE)",
            "masque", "MASQUE", "MASQUE",
            "wg", "WireGuard", "WireGuard",
            "gool", "Gool", "Gool",
            "mim", "MASQUE-in-MASQUE", "MASQUE-in-MASQUE"));
        conn.add(choice("transport", null, "ترابری MASQUE", "MASQUE transport",
            "", "پیش‌فرض", "Default",
            "h3", "HTTP/3 (QUIC)", "HTTP/3 (QUIC)",
            "h2", "HTTP/2", "HTTP/2"));
        conn.add(choice("scan", "AETHER_SCAN", "حالت اسکن", "Scan mode",
            "", "پیش‌فرض (Balanced)", "Default (Balanced)",
            "turbo", "Turbo", "Turbo",
            "balanced", "Balanced", "Balanced",
            "thorough", "Thorough", "Thorough",
            "verified", "Verified", "Verified",
            "ironclad", "Ironclad", "Ironclad"));
        conn.add(choice("ip", "AETHER_IP", "نوع آی‌پی اسکن", "Scan IP type",
            "", "پیش‌فرض (IPv4)", "Default (IPv4)",
            "v4", "فقط IPv4", "IPv4 only",
            "v6", "فقط IPv6", "IPv6 only",
            "both", "هر دو", "Both"));
        conn.add(text("custom_endpoint", null, "Endpoint سفارشی (خالی = اسکن خودکار)", "Custom endpoint (empty = auto-scan)"));
        conn.add(text("custom_port", null, "پورت سفارشی", "Custom port"));
        conn.add(text("peer", "AETHER_PEER", "نقطهٔ اتصال اجباری MASQUE/WG ‏(ip:port)", "Forced MASQUE/WG peer (ip:port)"));
        conn.add(text("wg_peer", "AETHER_WG_PEER", "نقطهٔ اتصال اجباری WireGuard ‏(ip:port)", "Forced WireGuard peer (ip:port)"));
        conn.add(text("gool_inner", "AETHER_GOOL_INNER", "نقطهٔ داخلی Gool ‏(ip:port)", "Gool inner peer (ip:port)"));
        conn.add(text("nat64", "AETHER_NAT64", "NAT64 برای Gool", "NAT64 for Gool"));
        conn.add(sw("gool_classic", "AETHER_GOOL_MODE", "Gool کلاسیک", "Classic Gool").on("classic"));
        conn.add(text("wiw_outer", "AETHER_WIW_OUTER_PEER", "هاپ بیرونی Gool کلاسیک", "Classic Gool outer hop"));
        conn.add(text("wiw_inner", "AETHER_WIW_INNER_PEER", "هاپ داخلی Gool کلاسیک", "Classic Gool inner hop"));
        conn.add(text("wiw_peers", "AETHER_WIW_PEERS", "هاپ‌های Gool کلاسیک", "Classic Gool peers"));
        conn.add(text("mim_outer", "AETHER_MIM_OUTER_PEER", "هاپ بیرونی MiM", "MiM outer hop"));
        conn.add(text("mim_inner", "AETHER_MIM_INNER_PEER", "هاپ داخلی MiM", "MiM inner hop"));
        conn.add(text("mim_peers", "AETHER_MIM_PEERS", "هاپ‌های MiM", "MiM peers"));
        conn.add(text("handshake_via", "AETHER_HANDSHAKE_VIA", "هندشیک از راه واسط (کد کشور یا URL پروکسی)", "Handshake via (country code or proxy URL)"));
        conn.add(choice("opener", "AETHER_OPENER", "Opener پیش از هندشیک HTTP/3", "Opener before HTTP/3 handshake",
            "", "خودکار", "Automatic",
            "auto", "Auto", "Auto",
            "stun", "STUN", "STUN",
            "quic-v2", "QUIC v2", "QUIC v2",
            "off", "خاموش", "Off"));
        conn.add(sw("no_quic_v2", "AETHER_QUIC_V2", "حذف QUIC v2 از حالت خودکار", "Leave QUIC v2 out of auto").on("0"));
        conn.add(text("h2_peer", "AETHER_MASQUE_H2_PEER", "نقطهٔ ترابری HTTP/2", "HTTP/2 transport peer"));
        conn.add(text("exit_loc", "AETHER_EXIT_LOC", "کشور خروجی مجاز/ممنوع", "Exit location allow/deny"));
        conn.add(text("exit_loc_secs", "AETHER_EXIT_LOC_SECS", "بازهٔ بررسی کشور خروجی (ثانیه)", "Exit location check interval (s)"));
        conn.add(choice("quick_reconnect", "AETHER_QUICK_RECONNECT", "اتصال سریع با گیت‌وی قبلی", "Quick reconnect with last gateway",
            "", "پیش‌فرض", "Default",
            "1", "روشن", "On",
            "0", "خاموش", "Off"));
        conn.add(text("upstream", "AETHER_UPSTREAM", "پروکسی بالادستی", "Upstream proxy"));
        conn.add(text("mark", "AETHER_MARK", "SO_MARK", "SO_MARK"));
        // Psiphon (user-friendly)
        conn.add(choice("psiphon", "AETHER_PSIPHON", "Psiphon", "Psiphon",
            "", "خاموش", "Off",
            "chain", "WARP Psiphon", "WARP Psiphon",
            "reverse", "Psiphon معکوس", "Psiphon reverse",
            "only", "فقط Psiphon", "Psiphon only"));
        conn.add(choice("psiphon_mode", "AETHER_PSIPHON_MODE", "اتصال Psiphon", "Psiphon connection",
            "", "خودکار", "Automatic",
            "auto", "Automatic", "Automatic",
            "cdn", "CDN", "CDN",
            "direct", "Direct", "Direct"));
        conn.add(text("psiphon_region", "AETHER_PSIPHON_REGION", "کشور خروجی Psiphon", "Psiphon exit country"));
        conn.add(text("psiphon_cdn_ips", "AETHER_PSIPHON_CDN_IPS", "آی‌پی‌های CDN fronting", "CDN fronting IPs"));
        conn.add(text("psiphon_cdn_sni", "AETHER_PSIPHON_CDN_SNI", "SNIهای لبهٔ CDN", "CDN edge SNIs"));
        conn.add(text("psiphon_cdn_sets", "AETHER_PSIPHON_CDN_SETS", "مجموعه‌های لبهٔ CDN برای اسکن", "CDN edge lists to scan"));
        conn.add(sw("psiphon_bundled", null, "شروع از فهرست سرورهای داخلی", "Start from the bundled server list"));
        conn.add(text("psiphon_bind", "AETHER_PSIPHON_BIND", "آدرس پروکسی Psiphon", "Psiphon proxy address"));
        conn.add(text("psiphon_http", "AETHER_PSIPHON_HTTP", "پروکسی HTTP برای Psiphon", "HTTP proxy for Psiphon"));
        conn.add(text("psiphon_config", "AETHER_PSIPHON_CONFIG", "فایل پیکربندی Psiphon", "Psiphon config file"));
        conn.add(text("psiphon_dir", "AETHER_PSIPHON_DIR", "پوشهٔ دادهٔ Psiphon", "Psiphon data directory"));
        conn.add(text("psiphon_bin", "AETHER_PSIPHON_BIN", "مسیر باینری Psiphon", "Psiphon binary path"));
        conn.add(text("psiphon_server_entries", "AETHER_PSIPHON_SERVER_ENTRIES", "فایل ورودی‌های سرور Psiphon", "Psiphon server entries file"));
        conn.add(text("psiphon_ready_secs", "AETHER_PSIPHON_READY_SECS", "مهلت آماده‌شدن Psiphon (ثانیه)", "Psiphon ready timeout (s)"));
        // Tor
        conn.add(choice("tor", "AETHER_TOR", "Tor", "Tor",
            "", "خاموش", "Off",
            "chain", "Tor داخل تونل", "Tor inside tunnel",
            "reverse", "Tor معکوس", "Tor reverse",
            "only", "فقط Tor", "Tor only"));
        conn.add(choice("tor_bridges_mode", "AETHER_TOR_BRIDGES", "پل‌های Tor", "Tor bridges",
            "", "پیش‌فرض", "Default",
            "auto", "خودکار", "Automatic",
            "off", "بدون پل", "No bridges"));
        conn.add(text("tor_bridge_lines", null, "خطوط پل Tor (هر خط یک پل)", "Tor bridge lines (one per line)"));
        conn.add(text("tor_bridge_file", "AETHER_TOR_BRIDGE_FILE", "فایل پل‌های Tor", "Tor bridge file"));
        conn.add(text("tor_relays", "AETHER_TOR_RELAYS", "رله‌های Tor", "Tor relays"));
        conn.add(choice("tor_relay_ports", "AETHER_TOR_RELAY_PORTS", "پورت رله‌های Tor", "Tor relay ports",
            "", "پیش‌فرض (وب)", "Default (web)",
            "web", "Web", "Web",
            "any", "همه", "Any"));
        conn.add(text("tor_bind", "AETHER_TOR_BIND", "آدرس پروکسی Tor", "Tor proxy address"));
        conn.add(text("tor_http", "AETHER_TOR_HTTP", "پروکسی HTTP برای Tor", "HTTP proxy for Tor"));
        conn.add(text("tor_dir", "AETHER_TOR_DIR", "پوشهٔ دادهٔ Tor", "Tor data directory"));
        conn.add(text("tor_pt", "AETHER_TOR_PT", "ترابری قابل‌اتصال Tor", "Tor pluggable transport"));
        conn.add(text("tor_pt_dir", "AETHER_TOR_PT_DIR", "پوشهٔ ترابری‌های Tor", "Tor PT directory"));
        conn.add(text("tor_country", "AETHER_TOR_COUNTRY", "کشور پل Tor", "Tor bridge country"));
        conn.add(text("tor_check", "AETHER_TOR_CHECK", "میزبان بررسی Tor", "Tor check host"));
        conn.add(text("tor_log", "AETHER_TOR_LOG", "سطح لاگ Tor", "Tor log level"));
        conn.add(text("tor_direct_secs", "AETHER_TOR_DIRECT_SECS", "مهلت Tor مستقیم (ثانیه)", "Tor direct timeout (s)"));
        conn.add(text("tor_stall_secs", "AETHER_TOR_STALL_SECS", "مهلت توقف پل Tor (ثانیه)", "Tor bridge stall timeout (s)"));
        conn.add(text("tor_bridge_secs", "AETHER_TOR_BRIDGE_SECS", "مهلت پل Tor (ثانیه)", "Tor bridge timeout (s)"));
        cats.add(conn);

        // ---- MASQUE & obfuscation ----
        Category masque = new Category("MASQUE و مبهم‌سازی", "MASQUE & obfuscation");
        masque.add(choice("noize", "AETHER_NOIZE", "پروفایل مبهم‌سازی (Noize)", "Obfuscation profile (Noize)",
            "", "پیش‌فرض", "Default",
            "off", "خاموش", "Off",
            "light", "Light", "Light",
            "firewall", "Firewall", "Firewall",
            "balanced", "Balanced", "Balanced",
            "gfw", "GFW", "GFW",
            "aggressive", "Aggressive", "Aggressive"));
        masque.add(text("masque_sni", "AETHER_MASQUE_SNI", "نام سرور MASQUE ‏(SNI)", "MASQUE server name (SNI)"));
        masque.add(sw("fragment", "AETHER_MASQUE_H2_FRAGMENT", "تکه‌تکه‌کردن ClientHello", "Fragment ClientHello"));
        masque.add(text("fragment_size", "AETHER_MASQUE_H2_FRAGMENT_SIZE", "اندازهٔ تکه‌ها", "Fragment size"));
        masque.add(text("fragment_delay", "AETHER_MASQUE_H2_FRAGMENT_DELAY", "تأخیر بین تکه‌ها (میلی‌ثانیه)", "Fragment delay (ms)"));
        masque.add(sw("no_data_check", "AETHER_MASQUE_NO_DATA_CHECK", "ردکردن اعتبارسنجی داده", "Skip data-plane validation"));
        masque.add(sw("wg_no_data_check", "AETHER_WG_NO_DATA_CHECK", "ردکردن اعتبارسنجی دادهٔ WireGuard", "Skip WireGuard data validation"));
        masque.add(text("validate_secs", "AETHER_MASQUE_VALIDATE_SECS", "مهلت اعتبارسنجی (ثانیه)", "Validation timeout (s)"));
        masque.add(text("wg_validate_secs", "AETHER_WG_VALIDATE_SECS", "مهلت اعتبارسنجی WireGuard (ثانیه)", "WireGuard validation timeout (s)"));
        masque.add(text("startup_secs", "AETHER_MASQUE_STARTUP_SECS", "مهلت راه‌اندازی MASQUE (ثانیه)", "MASQUE startup deadline (s)"));
        masque.add(text("reconnect_secs", "AETHER_MASQUE_RECONNECT_SECS", "تأخیر اتصال مجدد (ثانیه)", "Reconnect delay (s)"));
        masque.add(text("wg_reconnect_secs", "AETHER_WG_RECONNECT_SECS", "تأخیر اتصال مجدد WireGuard (ثانیه)", "WireGuard reconnect delay (s)"));
        masque.add(text("h2_keepalive_secs", "AETHER_MASQUE_H2_KEEPALIVE_SECS", "Keepalive ‏HTTP/2 (ثانیه)", "HTTP/2 keepalive (s)"));
        masque.add(text("h2_keepalive_timeout", "AETHER_MASQUE_H2_KEEPALIVE_TIMEOUT_SECS", "مهلت Keepalive ‏HTTP/2 (ثانیه)", "HTTP/2 keepalive timeout (s)"));
        cats.add(masque);

        // ---- WireGuard ----
        Category wg = new Category("WireGuard", "WireGuard");
        wg.add(text("wg_keepalive", "AETHER_WG_KEEPALIVE", "Keepalive ‏(ثانیه)", "Keepalive (s)"));
        wg.add(sw("wg_no_profile_retry", "AETHER_WG_NO_PROFILE_RETRY", "بدون تلاش پروفایل‌های دیگر هنگام اسکن", "No other-profile retry during scan"));
        wg.add(text("wg_stale_secs", "AETHER_WG_STALE_SECS", "مهلت سکوت تونل WireGuard (ثانیه)", "WireGuard stale timeout (s)"));
        wg.add(text("wg_endpoint_cooldown", "AETHER_WG_ENDPOINT_COOLDOWN_SECS", "حذف موقت نقطهٔ اتصال ناموفق از اسکن (ثانیه)", "Failed endpoint scan cooldown (s)"));
        cats.add(wg);

        // ---- TLS & ECH ----
        Category tls = new Category("TLS و ECH", "TLS & ECH");
        tls.add(choice("tls_verify", "AETHER_TLS_VERIFY", "بررسی گواهی", "Certificate verification",
            "", "پیش‌فرض", "Default", "1", "روشن", "On", "0", "خاموش", "Off"));
        tls.add(sw("insecure", "AETHER_INSECURE", "ردکردن بررسی ریشهٔ گواهی", "Skip root certificate checks"));
        tls.add(text("ech", "AETHER_ECH", "ECH ‏(auto یا کلید base64)", "ECH (auto or base64 key)"));
        tls.add(text("ech_dns", "AETHER_ECH_DNS", "ریزالور ECH", "ECH resolver"));
        tls.add(text("ech_domain", "AETHER_ECH_DOMAIN", "دامنهٔ کلید ECH", "ECH key domain"));
        tls.add(text("tls_ciphers", "AETHER_TLS_CIPHERS", "سایفرهای TLS 1.2", "TLS 1.2 ciphers"));
        tls.add(text("tls13_ciphers", "AETHER_TLS13_CIPHERS", "سایفرهای TLS 1.3", "TLS 1.3 ciphers"));
        tls.add(text("tls_groups", "AETHER_TLS_GROUPS", "گروه‌های TLS", "TLS groups"));
        tls.add(text("tls_key_shares", "AETHER_TLS_KEY_SHARES", "Key Shareهای TLS", "TLS key shares"));
        tls.add(text("tls_sigalgs", "AETHER_TLS_SIGALGS", "الگوریتم‌های امضا", "Signature algorithms"));
        tls.add(text("tls_cert_compression", "AETHER_TLS_CERT_COMPRESSION", "فشرده‌سازی گواهی", "Certificate compression"));
        tls.add(choice("tls_alps", "AETHER_TLS_ALPS", "ALPS", "ALPS",
            "", "پیش‌فرض", "Default", "new", "New", "New", "old", "Old", "Old"));
        tls.add(text("tls_trust_anchors", "AETHER_TLS_TRUST_ANCHORS", "Trust Anchorها", "Trust anchors"));
        tls.add(text("tls_server_padding", "AETHER_TLS_SERVER_PADDING", "Padding سرور", "Server padding"));
        tls.add(sw("disable_grease", "AETHER_DISABLE_GREASE", "غیرفعال‌کردن GREASE", "Disable GREASE"));
        tls.add(sw("enable_grease_sigalgs", "AETHER_ENABLE_GREASE_SIGALGS", "GREASE در SigAlgs", "GREASE in SigAlgs"));
        tls.add(sw("enable_ech_grease", "AETHER_ENABLE_ECH_GREASE", "GREASE در ECH", "GREASE in ECH"));
        tls.add(sw("disable_ocsp", "AETHER_DISABLE_OCSP_STAPLING", "غیرفعال‌کردن OCSP Stapling", "Disable OCSP stapling"));
        tls.add(sw("disable_sct", "AETHER_DISABLE_SCT", "غیرفعال‌کردن SCT", "Disable SCT"));
        tls.add(sw("disable_session_ticket", "AETHER_DISABLE_SESSION_TICKET", "غیرفعال‌کردن Session Ticket", "Disable session ticket"));
        tls.add(sw("disable_ext_perm", "AETHER_DISABLE_EXTENSION_PERMUTATION", "غیرفعال‌کردن جابه‌جایی اکستنشن‌ها", "Disable extension permutation"));
        tls.add(choice("fingerprint", null, "Fingerprint", "Fingerprint",
            "", "پیش‌فرض", "Default", "chrome", "Chrome", "Chrome", "firefox", "Firefox", "Firefox"));
        cats.add(tls);

        // ---- Local network ----
        Category local = new Category("شبکهٔ محلی", "Local network");
        local.add(choice("mode", null, "حالت اتصال", "Connection mode",
            "vpn", "VPN کامل", "Full VPN",
            "proxy", "حالت پروکسی", "Proxy mode"));
        local.add(text("bind", "AETHER_SOCKS", "پورت SOCKS5 محلی (آدرس:پورت)", "Local SOCKS5 (address:port)"));
        local.add(text("http_proxy", "AETHER_HTTP_PROXY", "پروکسی HTTP محلی", "Local HTTP proxy"));
        local.add(text("dns", "AETHER_DNS", "DNS داخل تونل", "DNS inside the tunnel"));
        local.add(choice("target_strategy", null, "targetStrategy", "targetStrategy",
            "", "پیش‌فرض", "Default",
            "ForceIPv4v6", "ForceIPv4v6", "ForceIPv4v6",
            "ForceIPv6v4", "ForceIPv6v4", "ForceIPv6v4",
            "ForceIPv4", "ForceIPv4", "ForceIPv4",
            "ForceIPv6", "ForceIPv6", "ForceIPv6"));
        local.add(sw("allow_lan", null, "Allow LAN", "Allow LAN"));
        cats.add(local);

        // ---- Routing ----
        Category routing = new Category("مسیریابی", "Routing");
        routing.add(text("route_block", "AETHER_ROUTE_BLOCK", "مسدودها (دامنه/IP/پورت با کاما)", "Blocked (domain/IP/port, comma-separated)"));
        routing.add(text("route_direct", "AETHER_ROUTE_DIRECT", "مستقیم‌های بدون تونل (با کاما)", "Direct without tunnel (comma-separated)"));
        routing.add(text("routes_file", "AETHER_ROUTES_FILE", "فایل مسیرها", "Routes file"));
        routing.add(sw("route_sniff_off", "AETHER_ROUTE_SNIFF", "غیرفعال‌کردن خواندن نام سرور برای مسیریابی", "Disable server-name sniffing for routing").on("0"));
        routing.add(text("route_sniff_ms", "AETHER_ROUTE_SNIFF_MS", "مهلت خواندن نام سرور (میلی‌ثانیه)", "Server-name sniff timeout (ms)"));
        cats.add(routing);

        // ---- Zero Trust ----
        Category zt = new Category("Zero Trust سازمانی", "Zero Trust");
        zt.add(text("team", "AETHER_TEAM", "نام تیم", "Team name"));
        zt.add(text("access_id", "AETHER_ACCESS_CLIENT_ID", "شناسهٔ توکن سرویس", "Service token client ID"));
        zt.add(text("access_secret", "AETHER_ACCESS_CLIENT_SECRET", "رمز توکن سرویس", "Service token secret"));
        zt.add(text("access_email", "AETHER_ACCESS_EMAIL", "ایمیل ورود یک‌بارمصرف", "One-time code email"));
        zt.add(text("access_token", "AETHER_ACCESS_TOKEN", "توکن ثبت‌نام", "Enrolment token"));
        zt.add(sw("gateway", "AETHER_GATEWAY", "عبور از Gateway سازمان", "Through organization gateway"));
        cats.add(zt);

        // ---- Key registration & API ----
        Category api = new Category("ثبت کلید و API", "Key registration & API");
        api.add(text("api_address", "AETHER_API_ADDRESS", "آدرس API وارپ", "WARP API address"));
        api.add(text("api_sni", "AETHER_API_SNI", "SNI مربوط به API", "API SNI"));
        api.add(text("api_host", "AETHER_API_HOST", "هاست API", "API host"));
        api.add(text("config_path", "AETHER_CONFIG", "مسیر پیکربندی هویت", "Identity config path"));
        api.add(text("wg_config_path", "AETHER_WG_CONFIG", "مسیر پیکربندی WireGuard", "WireGuard config path"));
        api.add(text("masque_config_path", "AETHER_MASQUE_CONFIG", "مسیر پیکربندی MASQUE", "MASQUE config path"));
        api.add(choice("reprovision", "AETHER_REPROVISION", "جایگزینی خودکار هویت ردشده", "Auto-replace refused identity",
            "", "پیش‌فرض", "Default", "1", "روشن", "On", "0", "خاموش", "Off"));
        cats.add(api);

        // ---- General & debug ----
        Category debug = new Category("عمومی و اشکال‌زدایی", "General & debug");
        debug.add(choice("perf", "AETHER_PERF_PROFILE", "پروفایل منابع", "Resource profile",
            "", "خودکار", "Automatic", "low", "Low", "Low", "medium", "Medium", "Medium", "high", "High", "High"));
        debug.add(choice("log_level", "AETHER_LOG_LEVEL", "سطح لاگ", "Log level",
            "", "پیش‌فرض (info)", "Default (info)",
            "error", "error", "error", "warn", "warn", "warn", "info", "info", "info",
            "debug", "debug", "debug", "trace", "trace", "trace"));
        debug.add(sw("stats", "AETHER_STATS", "لاگ آمار ترافیک", "Traffic stats log"));
        debug.add(text("stats_secs", "AETHER_STATS_SECS", "بازهٔ لاگ آمار (ثانیه)", "Stats interval (s)"));
        debug.add(text("max_clients", "AETHER_MAX_CLIENTS", "حداکثر کلاینت هم‌زمان", "Max simultaneous clients"));
        debug.add(text("half_close_secs", "AETHER_HALF_CLOSE_SECS", "مهلت Half-close (ثانیه)", "Half-close timeout (s)"));
        debug.add(text("tcp_keepalive_secs", "AETHER_TCP_KEEPALIVE_SECS", "Keepalive ‏TCP (ثانیه)", "TCP keepalive (s)"));
        debug.add(text("tcp_connect_secs", "AETHER_TCP_CONNECT_SECS", "مهلت اتصال TCP (ثانیه)", "TCP connect timeout (s)"));
        debug.add(text("ironclad_port", "AETHER_IRONCLAD_PORT", "پورت اسکن Ironclad", "Ironclad scan port"));
        debug.add(text("extra_args", null, "آرگومان‌های اضافهٔ هسته (دستی)", "Extra core arguments (manual)"));
        cats.add(debug);

        return cats;
    }

    public static List<Field> allFields() {
        List<Field> out = new ArrayList<>();
        for (Category c : categories()) out.addAll(c.fields);
        return out;
    }
}
