package rocqstar
package cli.options

import com.monovore.decline.Opts
import com.monovore.decline.Argument
import cats.data.ValidatedNel
import cats.data.Validated
import cats.data.NonEmptyList

object ValidatedNel:
    def oneFromEither[A](either: Either[String, A]): ValidatedNel[String, A] =
        Validated.fromEither(either.left.map(NonEmptyList.one))

given Argument[RocqPath] with
    def defaultMetavar: String =
        "Theorems.v"

    def read(string: String): ValidatedNel[String, RocqPath] =
        ValidatedNel.oneFromEither(RocqPath.parse(string))

given Argument[Pipeline] with
    def defaultMetavar: String =
        Pipeline.values.mkString(" | ")

    def read(string: String): ValidatedNel[String, Pipeline] =
        ValidatedNel.oneFromEither(Pipeline.parse(string))

given Argument[Output] with

    def readOutputDirectory(string: String): ValidatedNel[String, Output.Directory] =
        ValidatedNel.oneFromEither(OutputDirectory.parse(string)).map(Output.Directory.apply)

    def readOutputConsole(string: String): ValidatedNel[String, Output.Console.type] =
        ValidatedNel.oneFromEither(Either.cond(string == "stdout", Output.Console, "Invalid output: $string"))

    def defaultMetavar: String =
        "'stdout' or valid directory"

    def read(string: String): ValidatedNel[String, Output] =
        readOutputDirectory(string) orElse readOutputConsole(string)

given Argument[scribe.Level] with
    def defaultMetavar: String =
        "trace | debug | info | warn | error"

    def read(string: String): ValidatedNel[String, scribe.Level] =
        ValidatedNel.oneFromEither(
            scribe.Level.get(string)
                .toRight(s"Invalid log level: $string (expected: trace | debug | info | warn | error)")
        )

def rocqPath: Opts[RocqPath] =
    Opts.option("input", "The input Rocq file to parse")

def pipeline: Opts[Pipeline] =
    Opts.option("pipeline", "The pipeline to use")

def output: Opts[Output] =
    Opts.option("output", "The output to use")

def logLevel: Opts[scribe.Level] =
    Opts.option[scribe.Level]("log-level", "The log level to use").withDefault(scribe.Level.Info)
