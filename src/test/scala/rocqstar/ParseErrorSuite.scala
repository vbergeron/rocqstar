package rocqstar

import java.nio.file.{Files, Paths}

class ParseErrorSuite extends munit.FunSuite:

    // --- RocqPath ---

    test("RocqPath rejects file without .v extension") {
        val result = RocqPath.parse("Foo.ml")
        assert(result.isLeft)
        assert(clue(result.left.get).contains("not a valid Rocq file"))
    }

    test("RocqPath rejects empty string") {
        val result = RocqPath.parse("")
        assert(result.isLeft)
    }

    test("RocqPath accepts valid .v file") {
        val result = RocqPath.parse("Theorems.v")
        assert(result.isRight)
    }

    test("RocqPath accepts path with directories") {
        val result = RocqPath.parse("some/dir/Theorems.v")
        assert(result.isRight)
    }

    // --- OutputDirectory ---

    test("OutputDirectory rejects non-existent path") {
        val result = OutputDirectory.parse("/nonexistent/path/that/should/not/exist")
        assert(result.isLeft)
        assert(clue(result.left.get).contains("not a valid output directory"))
    }

    test("OutputDirectory rejects a regular file") {
        val tmp = Files.createTempFile("test", ".txt")
        try
            val result = OutputDirectory.parse(tmp.toString)
            assert(result.isLeft)
            assert(clue(result.left.get).contains("not a valid output directory"))
        finally Files.deleteIfExists(tmp)
    }

    test("OutputDirectory accepts an existing directory") {
        val tmp = Files.createTempDirectory("test-dir")
        try
            val result = OutputDirectory.parse(tmp.toString)
            assert(result.isRight)
        finally Files.deleteIfExists(tmp)
    }

    // --- Pipeline ---

    test("Pipeline rejects unknown value") {
        val result = Pipeline.parse("unknown")
        assert(result.isLeft)
        assert(clue(result.left.get).contains("Invalid pipeline"))
    }

    test("Pipeline rejects empty string") {
        val result = Pipeline.parse("")
        assert(result.isLeft)
    }

    test("Pipeline rejects case-sensitive mismatch") {
        val result = Pipeline.parse("PPrint")
        assert(result.isLeft)
    }

    test("Pipeline accepts pprint") {
        assertEquals(Pipeline.parse("pprint"), Right(Pipeline.PPrint))
    }

    test("Pipeline accepts scala") {
        assertEquals(Pipeline.parse("scala"), Right(Pipeline.Scala))
    }
