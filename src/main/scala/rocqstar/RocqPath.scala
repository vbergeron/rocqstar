package rocqstar

import java.nio.file.Path
import java.nio.file.Paths

opaque type RocqPath = Path

object RocqPath:
    inline def unsafe(path: Path): RocqPath = path

    inline def parse(input: String): Either[String, RocqPath] =
        try
            val path = Paths.get(input)
            if path.toString.endsWith(".v")
            then Right(unsafe(path))
            else Left(s"File $path is not a valid Rocq file (must end with .v)")
        catch case e: Throwable => Left(s"Invalid path: $input")

    extension (inline path: RocqPath) inline def value: Path = path
