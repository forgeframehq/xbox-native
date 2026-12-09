package dev.forgeframe.xboxnative;

/**
 * Games the builder knows about, matched by the SHA-256 of default.xex.
 * Each entry will grow into a full game profile (code map, fixes, build
 * settings). Status says how far that profile is.
 */
public final class GameCatalog {
    public enum Status { PLAYABLE_ELSEWHERE, IN_PROGRESS, NOT_SUPPORTED }

    public static final class Version {
        public final String game, region, xexSha256; public final Status status; public final String note;
        Version(String game, String region, String xexSha256, Status status, String note) {
            this.game = game; this.region = region; this.xexSha256 = xexSha256; this.status = status; this.note = note;
        }
    }

    private static final String FABLE2_OK = "Fable II profile comes from FableDroid. Builder support is step 1.";
    private static final String FABLE2_NO = "This Fable II version has no profile yet.";
    private static final String FABLE3 = "Fable III profile is being built. Send this default.xex to Claude.";

    // Fable II hashes from FableDroid's constants/game_versions.json (MIT).
    // Fable III USA/Europe hash from the Fable-III-PC research notes.
    public static final Version[] ALL = {
        new Version("Fable II", "GOTY USA/Europe", "88c4ef2e18e65409444d1b068eff921d1f7e180a5ae64edc64ba6b0872372662", Status.PLAYABLE_ELSEWHERE, FABLE2_OK),
        new Version("Fable II", "GOTY Germany", "3f36e7870a06e04b3702760e93c61b1c7fded321b94021da6bfa120b424e6eb4", Status.PLAYABLE_ELSEWHERE, FABLE2_OK),
        new Version("Fable II", "GOTY France", "0e1ea96ded3407874cbbb3a9587d79f1340a57a9d1ba2feebcfdbc9ed1e4b6e5", Status.PLAYABLE_ELSEWHERE, FABLE2_OK),
        new Version("Fable II", "GOTY Italy", "27a7ad9d66df4131a7fc352829d9df4df40206350ec63c7ee1b53bd71b203da0", Status.PLAYABLE_ELSEWHERE, FABLE2_OK),
        new Version("Fable II", "GOTY Russia", "aaf100ce83994d178c6585ab502babfd6b3c9d0739017e96e6e5d61bcbbca943", Status.PLAYABLE_ELSEWHERE, FABLE2_OK),
        new Version("Fable II", "GOTY Spain", "6422e22327b576f6d188206ab00112eedc780f3d130a45ca6ac42f7e4b99da6c", Status.PLAYABLE_ELSEWHERE, FABLE2_OK),
        new Version("Fable II", "German retail/TU1", "cec9238ef5d7b391345a8897ef00a4673ae4f106f89385c81723ba5f9d0807b5", Status.NOT_SUPPORTED, FABLE2_NO),
        new Version("Fable II", "Japan", "3ca11c7b9b62e4935b42118f6d3d52bc33a7d72b3ced852e46c2236dd627972d", Status.NOT_SUPPORTED, FABLE2_NO),
        new Version("Fable II", "GOTY Asia", "7a680559a20178b15745c20180a31fa905bbdab3da9f8a146646bb90267364eb", Status.NOT_SUPPORTED, FABLE2_NO),
        new Version("Fable II", "GOTY Latin America", "7472468f71f31663898dd006b4750c8f07f7947ed0ed1d95d316bd3762cbfb00", Status.NOT_SUPPORTED, FABLE2_NO),
        new Version("Fable III", "USA/Europe", "fc725386570788ee08b72a3bff06cf8227c17922e322fe45860348dda31ddd54", Status.IN_PROGRESS, FABLE3),
    };

    public static Version find(String sha256) {
        for (Version v : ALL) if (v.xexSha256.equalsIgnoreCase(sha256)) return v;
        return null;
    }
}
