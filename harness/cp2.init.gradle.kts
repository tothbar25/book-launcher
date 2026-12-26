allprojects {
    tasks.register("dumpTestTaskCp") {
        doLast {
            val t = tasks.findByName("testDebugUnitTest") as? org.gradle.api.tasks.testing.Test
            if (t != null) java.io.File("/tmp/testtaskcp.txt").writeText(
                t.classpath.files.joinToString(":") { it.absolutePath })
        }
    }
}
