plugins {
    id("net.neoforged.moddev")
}

neoForge {
    version = project.property("neoforge_version") as String
    runs {
        register("client") { client() }
        register("server") {
            server()
            programArgument("--nogui")
        }
    }
    mods {
        register("neo_favorite_items") {
            sourceSet(sourceSets.main.get())
        }
    }
}
