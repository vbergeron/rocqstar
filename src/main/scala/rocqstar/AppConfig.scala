package rocqstar

case class AppConfig(
    input: RocqPath,
    output: Output,
    pipeline: Pipeline,
    logLevel: scribe.Level
)
