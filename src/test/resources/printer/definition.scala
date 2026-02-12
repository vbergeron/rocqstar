def const[A](a: A, b: A): A =
  a

def apply_fun[A, B](f: A => B, a: A): B =
  f(a)

def compose[A, B, C](g: B => C, f: A => B, a: A): C =
  g(f(a))

def let_example[A](a: A): A =
  val x = a
  x
