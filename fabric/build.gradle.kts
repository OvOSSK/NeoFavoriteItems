plugins {
    id("net.fabricmc.fabric-loom")
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "neo_favorite_items_gametest"
        enableClientGameTests = false
    }
}
