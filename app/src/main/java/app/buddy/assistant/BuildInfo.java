package app.buddy.assistant;

/** Single source of the app version; read by build.sh and app/build.gradle.kts. */
final class BuildInfo {
    static final String VERSION = "4.0.0";
    static final int VERSION_CODE = 700;

    private BuildInfo() {
    }
}
