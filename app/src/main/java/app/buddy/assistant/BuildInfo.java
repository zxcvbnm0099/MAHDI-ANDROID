package app.buddy.assistant;

/** Single source of the app version; read by build.sh and app/build.gradle.kts. */
final class BuildInfo {
    static final String VERSION = "4.1.0";
    static final int VERSION_CODE = 704;

    private BuildInfo() {
    }
}
