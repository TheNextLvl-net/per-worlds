plugins {
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24" apply false
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.+")
    compileOnly(project(":api"))
}

subprojects {
    apply { plugin("io.papermc.paperweight.userdev") }

    dependencies {
        "compileOnly"(project(":api"))
        "compileOnlyApi"(project(":version-specifics"))
    }
}
