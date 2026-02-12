package rocqstar

import java.nio.file.{Files, Paths}
import fastparse.Parsed

class PipelineSuite extends munit.FunSuite:
    val parserDir  = Paths.get(getClass.getResource("/parser").toURI)
    val printerDir = Paths.get(getClass.getResource("/printer").toURI)
    val vFiles     = parserDir.toFile.listFiles.filter(_.getName.endsWith(".v"))

    vFiles.foreach { vFile =>
        val baseName   = vFile.getName.stripSuffix(".v")
        val scalaFile  = printerDir.resolve(s"$baseName.scalatxt").toFile

        test(s"$baseName.v -> $baseName.scalatxt") {
            val input    = Files.readString(vFile.toPath)
            val expected = Files.readString(scalaFile.toPath)

            val parsed = RocqParser.parseDocument(input)
            assert(parsed.isSuccess, s"Parse failed for ${vFile.getName}")

            val commands = parsed.get.value.toList
            val decls    = ScalaCodegen.translate(commands)
            val actual   = ScalaPrinter.print(decls)

            assertEquals(actual, expected, s"Output mismatch for ${vFile.getName}")
        }
    }
