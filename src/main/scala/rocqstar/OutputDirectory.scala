package rocqstar

import java.nio.file.Path
import java.nio.file.Paths

opaque type OutputDirectory = Path

object OutputDirectory:
    inline def unsafe(path: Path): OutputDirectory = path

    inline def parse(input: String): Either[String, OutputDirectory] =
        try
            val path = Paths.get(input)
            if path.toFile().isDirectory()
            then Right(unsafe(path))
            else Left(s"File $path is not a valid output directory (must be a directory)")
        catch case e: Throwable => Left(s"Invalid path: $input")

    extension (inline dir: OutputDirectory) inline def value: Path = dir
