package proyecto

import org.scalatest.funsuite.AnyFunSuite
import org.junit.runner.RunWith
import org.scalatestplus.junit.JUnitRunner
import Similitud._
import SimilitudPar._

/**
 * Pruebas de contrato de la versión paralela: cada una compara contra la
 * versión secuencial, que es la condición que pide el enunciado. No se
 * modifican.
 */
@RunWith(classOf[JUnitRunner])
class SimilitudParTest extends AnyFunSuite {

  val c1: Corpus = Vector(
    ("d0", Vector("el", "gato", "duerme", "en", "el", "sofa")),
    ("d1", Vector("el", "gato", "duerme", "en", "la", "alfombra")),
    ("d2", Vector("la", "lluvia", "moja", "el", "parque")))

  val c2: Corpus = Vector(
    ("e0", Vector("la", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e1", Vector("toda", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e2", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "tareas", "independientes")),
    ("e3", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "hilos", "independientes")))

  val corpusA: Corpus = Vector(
    ("a0", Vector("a", "b", "c", "d")),
    ("a1", Vector("a", "b", "c", "e")),
    ("a2", Vector("x", "y", "z")),
    ("a3", Vector("a", "b", "c", "d")))

  val corpusB: Corpus = Vector(
    ("b0", Vector("uno", "dos", "tres", "cuatro", "cinco")),
    ("b1", Vector("uno", "dos", "tres", "cuatro", "seis")),
    ("b2", Vector("tres", "cuatro", "cinco", "seis", "siete")),
    ("b3", Vector("otro", "texto", "sin", "relacion", "alguna")))

  test("huellasPar: da lo mismo que la secuencial") {
    assert(huellasPar(c1, 3) == huellas(c1, 3))
    assert(huellasPar(c2, 3) == huellas(c2, 3))
  }

  test("similitudesPar: da lo mismo que la secuencial, y conserva el orden") {
    val hs = huellas(c2, 3)
    val ps = parejas(c2.length)
    assert(similitudesPar(hs, ps, 1) == similitudes(hs, ps))
    assert(similitudesPar(hs, ps, 100) == similitudes(hs, ps))
  }

  test("fusionar: une los conjuntos del fragmento que está en los dos") {
    val g: Fragmento = Vector("a", "b")
    val h: Fragmento = Vector("c", "d")
    val i1: Indice = Map(g -> Set(0), h -> Set(1))
    val i2: Indice = Map(g -> Set(2))
    assert(fusionar(i1, i2) == Map(g -> Set(0, 2), h -> Set(1)))
    assert(fusionar(i1, Map()) == i1)
  }

  test("indiceInvertidoPar: da lo mismo que la secuencial en los ejemplos") {
    assert(indiceInvertidoPar(huellas(c1, 3)) == indiceInvertido(huellas(c1, 3)))
    assert(indiceInvertidoPar(huellas(c2, 3)) == indiceInvertido(huellas(c2, 3)))
  }

  test("detectar: las cuatro versiones coinciden") {
    val directo = detectarDirecto(c2, 3, 0.3, 5)
    assert(detectarConIndice(c2, 3, 0.3, 5) == directo)
    assert(detectarDirectoPar(c2, 3, 0.3, 5, 2) == directo)
    assert(detectarConIndicePar(c2, 3, 0.3, 5, 2) == directo)
  }

  // ---------------- pruebas adicionales: huellasPar ----------------

  test("huellasPar: corpus vacío") {
    assert(huellasPar(Vector(), 3) == Vector())
  }

  test("huellasPar: un solo documento") {
    assert(huellasPar(Vector(c1(0)), 3) == huellas(Vector(c1(0)), 3))
  }

  test("huellasPar: documento más corto que k da huella vacía") {
    val c: Corpus = Vector(("a", Vector("x", "y")), c1(0))
    assert(huellasPar(c, 3) == huellas(c, 3))
    assert(huellasPar(c, 3)(0).isEmpty)
  }

  test("huellasPar: corpus de tamaño impar al azar, k = 2") {
    val c = corpusAlAzar(7, 30, 5)
    assert(huellasPar(c, 2) == huellas(c, 2))
  }

  test("huellasPar: k = 1 sobre corpus al azar") {
    val c = corpusAlAzar(10, 20, 6)
    assert(huellasPar(c, 1) == huellas(c, 1))
  }

  // ---------------- pruebas adicionales: similitudesPar ----------------

  test("similitudesPar: vector de parejas vacío") {
    assert(similitudesPar(huellas(c2, 3), Vector(), 1) == Vector())
  }

  test("similitudesPar: valor conocido J(e0, e1) = 0.75") {
    val hs = huellas(c2, 3)
    assert(similitudesPar(hs, Vector((0, 1)), 1) == Vector((0, 1, 0.75)))
  }

  test("similitudesPar: corte cero o negativo no se cuelga") {
    val hs = huellas(c2, 3)
    val ps = parejas(c2.length)
    assert(similitudesPar(hs, ps, 0) == similitudes(hs, ps))
    assert(similitudesPar(hs, ps, -5) == similitudes(hs, ps))
  }

  test("similitudesPar: varios cortes sobre corpus al azar") {
    val hs = huellas(corpusAlAzar(12, 40, 6), 2)
    val ps = parejas(12)
    val esperado = similitudes(hs, ps)
    assert(Vector(1, 3, 7, 20, 1000).forall(k => similitudesPar(hs, ps, k) == esperado))
  }

  test("similitudesPar: conserva el orden de las parejas dadas") {
    val hs = huellas(c2, 3)
    val ps = Vector((2, 3), (0, 1), (1, 3))
    assert(similitudesPar(hs, ps, 1).map(m => (m._1, m._2)) == ps)
  }

  // ---------------- pruebas adicionales: fusionar ----------------

  val fa: Fragmento = Vector("a", "b")
  val fc: Fragmento = Vector("c", "d")

  test("fusionar: dos índices vacíos") {
    assert(fusionar(Map(), Map()) == Map())
  }

  test("fusionar: claves disjuntas") {
    val i1: Indice = Map(fa -> Set(0))
    val i2: Indice = Map(fc -> Set(1))
    assert(fusionar(i1, i2) == Map(fa -> Set(0), fc -> Set(1)))
  }

  test("fusionar: primer índice vacío") {
    val i2: Indice = Map(fa -> Set(1, 2))
    assert(fusionar(Map(), i2) == i2)
  }

  test("fusionar: mismo fragmento con el mismo documento no duplica") {
    val i1: Indice = Map(fa -> Set(0, 1))
    val i2: Indice = Map(fa -> Set(1, 2))
    assert(fusionar(i1, i2) == Map(fa -> Set(0, 1, 2)))
  }

  test("fusionar: es conmutativa") {
    val i1: Indice = Map(fa -> Set(0), fc -> Set(1))
    val i2: Indice = Map(fa -> Set(2), fc -> Set(3))
    assert(fusionar(i1, i2) == fusionar(i2, i1))
  }

  // ---------------- pruebas adicionales: indiceInvertidoPar ----------------

  test("indiceInvertidoPar: sin huellas") {
    assert(indiceInvertidoPar(Vector()) == Map())
  }

  test("indiceInvertidoPar: un solo documento") {
    val hs = huellas(Vector(c1(0)), 3)
    assert(indiceInvertidoPar(hs) == indiceInvertido(hs))
  }

  test("indiceInvertidoPar: la mitad derecha queda con posiciones desplazadas") {
    val idx = indiceInvertidoPar(huellas(c2, 3))
    val f: Fragmento = Vector("el", "paralelismo", "divide")
    assert(idx(f) == Set(2, 3))
  }

  test("indiceInvertidoPar: corpus al azar de tamaño impar") {
    val hs = huellas(corpusAlAzar(9, 40, 6), 2)
    assert(indiceInvertidoPar(hs) == indiceInvertido(hs))
  }

  test("indiceInvertidoPar: corpus con copias") {
    val hs = huellas(corpusConCopias(6, 50, 30, 3, 0.7), 3)
    assert(indiceInvertidoPar(hs) == indiceInvertido(hs))
  }

  // ---------------- pruebas adicionales: detectarDirectoPar ----------------

  test("detectarDirectoPar: corpus vacío") {
    assert(detectarDirectoPar(Vector(), 3, 0.3, 5, 2) == Vector())
  }

  test("detectarDirectoPar: ordena por similitud y desempata por posición") {
    assert(detectarDirectoPar(corpusA, 2, 0.5, 10, 2) ==
      Vector((0, 3, 1.0), (0, 1, 0.5), (1, 3, 0.5)))
  }

  test("detectarDirectoPar: umbral mayor que 1 no deja ninguna pareja") {
    assert(detectarDirectoPar(corpusA, 2, 1.1, 5, 2) == Vector())
  }

  test("detectarDirectoPar: p = 1 deja solo la más parecida") {
    assert(detectarDirectoPar(corpusA, 2, 0.5, 1, 2) == Vector((0, 3, 1.0)))
  }

  test("detectarDirectoPar: copias exactas quedan al tope") {
    val c = corpusConCopias(8, 50, 40, 2, 1.0)
    val r = detectarDirectoPar(c, 3, 0.9, 5, 4)
    assert(r == detectarDirecto(c, 3, 0.9, 5))
    assert(r.map(m => (m._1, m._2)).toSet == Set((0, 8), (1, 9)))
  }

  // ---------------- pruebas adicionales: detectarConIndicePar ----------------

  test("detectarConIndicePar: corpus vacío") {
    assert(detectarConIndicePar(Vector(), 3, 0.3, 5, 2) == Vector())
  }

  test("detectarConIndicePar: devuelve las dos parejas candidatas con su similitud") {
    assert(detectarConIndicePar(corpusB, 3, 0.2, 10, 1) ==
      Vector((0, 1, 0.5), (0, 2, 0.2)))
  }

  test("detectarConIndicePar: un umbral más alto deja fuera la pareja de 0.2") {
    assert(detectarConIndicePar(corpusB, 3, 0.3, 10, 1) == Vector((0, 1, 0.5)))
  }

  test("detectarConIndicePar: copias exactas, igual que el directo") {
    val c = corpusConCopias(8, 50, 40, 2, 1.0)
    val r = detectarConIndicePar(c, 3, 0.9, 5, 4)
    assert(r == detectarDirecto(c, 3, 0.9, 5))
    assert(r.map(m => (m._1, m._2)).toSet == Set((0, 8), (1, 9)))
  }

  test("detectarConIndicePar: umbral mayor que 1 no deja ninguna pareja") {
    assert(detectarConIndicePar(corpusB, 3, 1.1, 5, 2) == Vector())
  }
}