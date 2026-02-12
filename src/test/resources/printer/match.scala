def match_example(b: mybool): mybool =
    b match
        case mytrue  => myfalse
        case myfalse => mytrue

def match_pair(p: mypair): mypair =
    p match
        case mkpair(x, y) => mkpair(y, x)

def match_wildcard(b: mybool): mybool =
    b match
        case _ => mytrue

def match_return(b: mybool): mybool =
    b match
        case mytrue  => myfalse
        case myfalse => mytrue
