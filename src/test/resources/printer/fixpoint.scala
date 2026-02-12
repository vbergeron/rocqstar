def plus(n: nat, m: nat): nat =
  n match
    case O => m
    case S(p) => S(plus(p, m))


def length[A](l: list[A]): nat =
  l match
    case nil(_) => O
    case cons(_, _, rest) => S(length(A, rest))


def map[A, B](f: A => B, l: list[A]): list[B] =
  l match
    case nil(_) => nil(B)
    case cons(_, x, rest) => cons(B, f(x), map(A, B, f, rest))


def countdown(n: nat): list[nat] =
  n match
    case O => cons(nat, O, nil(nat))
    case S(p) => cons(nat, n, countdown(p))

