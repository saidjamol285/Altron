pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "ALTRON"
include(":app", ":ui", ":voice", ":ai", ":router", ":device", ":memory", ":wake")
