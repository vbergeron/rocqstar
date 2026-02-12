package rocqstar
package cli

import rocqstar.RocqPath
import com.monovore.decline.Opts
import cats.syntax.all.*

def app: Opts[AppConfig] =
    (options.rocqPath, options.output, options.pipeline, options.logLevel).mapN(AppConfig.apply)
