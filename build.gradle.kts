plugins { java }

version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.codemc.io/repository/maven-releases/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    compileOnly("com.github.retrooper:packetevents-spigot:2.15.0")
    compileOnly("net.luckperms:api:5.4")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }

tasks.processResources {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}
