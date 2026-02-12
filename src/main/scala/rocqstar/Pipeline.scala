package rocqstar

enum Pipeline:
    case PPrint
    case Scala

object Pipeline:
    def parse(input: String): Either[String, Pipeline] =
        input match
            case "pprint" => Right(PPrint)
            case "scala"  => Right(Scala)
            case _        => Left(s"Invalid pipeline: $input (expected: pprint | scala)")
