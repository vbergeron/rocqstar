package rocqstar

import java.nio.file.{Files, Paths}

class ParserSuite extends munit.FunSuite:
    // get all the .v files from the classpath resource directory
    val dir   = Paths.get(getClass.getResource("/parser").toURI)
    val files = dir.toFile.listFiles.filter(_.getName.endsWith(".v"))

    files.foreach { file =>
        test(file.getName) {
            val input  = Files.readString(file.toPath)
            val result = RocqParser.parseDocument(input)
            assert:
                clue(input)
                clue(result)
                result.isSuccess
        }
    }
