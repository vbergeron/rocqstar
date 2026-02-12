package rocqstar

import com.monovore.decline.*
import cats.syntax.all.*
import fastparse.Parsed
import java.nio.file.{Files, Path, Paths}

def exit(message: String, code: Int = 1): Unit =
    scribe.error(message)
    sys.exit(code)

/** Derive the .scala output filename from the input .v path. */
def scalaFileName(input: RocqPath): String =
    val name = input.value.getFileName.toString
    name.stripSuffix(".v") + ".scala"

def writeOutput(config: AppConfig, content: String): Unit =
    config.output match
        case Output.Console          => print(content)
        case Output.Directory(dir)   =>
            val outPath = dir.value.resolve(scalaFileName(config.input))
            Files.writeString(outPath, content)
            scribe.info(s"Wrote ${outPath}")

def run(config: AppConfig): Unit =
    scribe.Logger.root.withMinimumLevel(config.logLevel).replace()
    scribe.debug(s"Parsing input file: ${config.input.value}")
    val input = new String(Files.readAllBytes(config.input.value))
    RocqParser.parseDocument(input) match
        case Parsed.Success(commands, _) =>
            scribe.debug(s"Parsed ${commands.size} commands")
            config.pipeline match
                case Pipeline.PPrint =>
                    commands.foreach(command => pprint.pprintln(command))
                case Pipeline.Scala  =>
                    scribe.debug("Translating to Scala AST")
                    val decls  = ScalaCodegen.translate(commands.toList)
                    val result = ScalaPrinter.print(decls)
                    writeOutput(config, result)
        case f: Parsed.Failure           =>
            val trace = f.trace()
            exit(s"Parse error: ${trace.longAggregateMsg}")

val projectName = "rocqstar"
val projectDesc = "Rocqstar - A Rocq to Scala compiler"

object Rocqstar
    extends CommandApp(
      name = projectName,
      header = projectDesc,
      main = cli.app.map(run)
    )
