sealed trait mybool

case object mytrue extends mybool

case object myfalse extends mybool

sealed trait mypair

case class mkpair(v0: mybool, v1: mybool) extends mypair
