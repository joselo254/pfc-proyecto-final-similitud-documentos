package proyecto

import scala.util.Random

/**
 * Detección de similitud entre documentos — versión secuencial.
 *
 * Cada documento se resume por el conjunto de sus fragmentos de k palabras
 * consecutivas, y dos documentos se comparan por el índice de Jaccard de esos
 * conjuntos. El índice invertido evita comparar las parejas que no comparten
 * ningún fragmento, cuya similitud es cero de antemano.
 *
 * Las firmas y los tipos permiten mantener separada la lógica secuencial.
 */
object Similitud {

  // Un fragmento es la secuencia de k palabras consecutivas.
  type Fragmento = Vector[String]

  // Un documento es una pareja con el id y sus palabras normalizadas.
  type Documento = (String, Vector[String])
  type Corpus = Vector[Documento]

  // La huella de un documento es el conjunto de sus fragmentos.
  type Huella = Set[Fragmento]

  // El indice invertido asocia a cada fragmento los documentos en los que
  // aparece, identificados por su posicion en el corpus.
  type Indice = Map[Fragmento, Set[Int]]

  // Una pareja de documentos, siempre con i < j, y una pareja medida.
  type Pareja = (Int, Int)
  type Medicion = (Int, Int, Double)

  // ---------------------------------------------------------------------------
  // Generación de entradas (ya implementadas, no se modifican)
  // ---------------------------------------------------------------------------

  val random = new Random()

  def documentoAlAzar(id: String, t: Int, v: Int): Documento =
    (id, Vector.fill(t)("p" + random.nextInt(v)))

  def corpusAlAzar(n: Int, t: Int, v: Int): Corpus =
    Vector.tabulate(n)(i => documentoAlAzar("D" + i, t, v))

  def copiaParcial(d: Documento, id: String, f: Double, v: Int): Documento = {
    val tomadas = (d._2.length * f).toInt
    (id, d._2.take(tomadas) ++
      Vector.fill(d._2.length - tomadas)("p" + random.nextInt(v)))
  }

  def corpusConCopias(n: Int, t: Int, v: Int, c: Int, f: Double): Corpus = {
    val base = corpusAlAzar(n, t, v)
    base ++ Vector.tabulate(c)(i => copiaParcial(base(i), "C" + i, f, v))
  }

  // ---------------------------------------------------------------------------
  // Exploración de entradas (ya implementadas, no se modifican)
  // ---------------------------------------------------------------------------

  def idDoc(d: Documento): String = d._1

  def palabrasDoc(d: Documento): Vector[String] = d._2

  def largoDoc(d: Documento): Int = d._2.length

  // ---------------------------------------------------------------------------
  // Aquí empieza su trabajo
  // ---------------------------------------------------------------------------

  /**
   * Pasa el texto a minúsculas, convierte en separador todo carácter que no
   * sea letra o dígito y devuelve el vector de palabras no vacías.
   */

  //funcion 1
  // primero se convierte a minusculas,se cambia cualquier caracter extraño por
  // un espacio,finalmente se separa y se convierte a vector[String]
  def normalizar(texto: String): Vector[String] = {
    texto.toLowerCase().replaceAll("[^\\p{L}\\p{Nd}]", " ").split(" ").toVector.filter(_.nonEmpty)
  }

  /**
   * Los t - k + 1 fragmentos de k palabras consecutivas, en el orden en que
   * aparecen; el vector vacío si el documento tiene menos de k palabras.
   */
  //si ts es menor a k o k<1 devuelve vector vacio sino se hace una llamada recursiva
  //para tomar un fragmento de longitud k
  def fragmentos(ts: Vector[String], k: Int): Vector[Fragmento] = {
    if (ts.length < k || k < 1) {
      Vector()
    }
    else {
      val fragmentito = ts.take(k)
      fragmentito +: fragmentos(ts.tail, k)
    }
  }

  /** El conjunto de fragmentos del documento: un repetido cuenta una vez. */
  //crea una huella, es decir un conjunto de fragmentos por cada documento,cada fragmento es distinto
  def huella(d: Documento, k: Int): Huella = {
    fragmentos(palabrasDoc(d), k).toSet
  }

  /** Una huella por documento del corpus, en el mismo orden. */
  //crea una huella para los distintos documentos
  def huellas(c: Corpus, k: Int): Vector[Huella] = {
    c.map(doc => huella(doc, k))
  }

  /**
   * Índice de Jaccard de dos huellas, el tamaño de la intersección sobre el de
   * la unión. Dos huellas vacías dan cero y no dividen por cero.
   */
  //si (h1 union h2)==(0,0)=>0.0 sino va a retornar la cantidad de huellas que tienen en comun
  def jaccard(h1: Huella, h2: Huella): Double = {
    val union = h1.union(h2).size.toDouble
    val interseccion = h1.intersect(h2).size.toDouble
    if (union == 0.0) 0.0
    else interseccion / union
  }

  /** Las n (n - 1) / 2 parejas (i, j) con i < j, en orden. */
  //dos generadores para comaprar n documentos ,para no comparar el mismo indice el segundo generador
  //empieza con el anterior +1
  def parejas(n: Int): Vector[Pareja] = {
    (for {
      i <- 0 until n
      j <- (i + 1) until n
    } yield (i, j)).toVector
  }

  /** La similitud de cada pareja que se le pase, en el mismo orden. */
  def similitudes(hs: Vector[Huella], ps: Vector[Pareja]): Vector[Medicion] =
    ps.map { case (i, j) => (i, j, jaccard(hs(i), hs(j))) }

  /**
   * El mapa de cada fragmento al conjunto de documentos donde aparece, con los
   * documentos identificados por su posición en el vector de huellas.
   */
  def indiceInvertido(hs: Vector[Huella]): Indice =
    hs.zipWithIndex.foldLeft(Map.empty[Fragmento, Set[Int]]) {
      case (indice, (huellaActual, posicion)) =>
        huellaActual.foldLeft(indice) { (acumulado, fragmento) =>
          acumulado.updated(
            fragmento,
            acumulado.getOrElse(fragmento, Set.empty[Int]) + posicion
          )
        }
    }

  /**
   * Las parejas que comparten al menos un fragmento, sin repetir y ordenadas.
   * Una misma pareja puede salir de varias entradas del índice.
   */
  def parejasCandidatas(idx: Indice): Vector[Pareja] =
    idx.values.toVector.flatMap { documentos =>
      val ordenados = documentos.toVector.sorted
      parejas(ordenados.length).map { case (i, j) =>
        (ordenados(i), ordenados(j))
      }
    }.distinct.sorted

  /**
   * Las mediciones que alcanzan el umbral, de mayor a menor similitud y
   * truncadas a p. Los empates se rompen por posición, de modo que el
   * resultado no dependa del orden en que llegaron las mediciones.
   */
  def ranking(ss: Vector[Medicion], umbral: Double, p: Int): Vector[Medicion] =
    ss.filter(_._3 >= umbral)
      .sortWith { (a, b) =>
        if (a._3 != b._3) a._3 > b._3
        else if (a._1 != b._1) a._1 < b._1
        else a._2 < b._2
      }
      .take(p)

  /** Solución directa: compara las n (n - 1) / 2 parejas. */
  def detectarDirecto(c: Corpus, k: Int, umbral: Double,
                      p: Int): Vector[Medicion] = {
  val hs = huellas(c, k)
  val ps = parejas(c.length)
  val ss = similitudes(hs, ps)
  ranking(ss, umbral , p)
}
  /** Solución con índice: compara solo las parejas candidatas. */
  def detectarConIndice(c: Corpus, k: Int, umbral: Double,
                        p: Int): Vector[Medicion] = {
    val hs = huellas(c, k)
    val idx = indiceInvertido(hs)
    val ps = parejasCandidatas(idx)
    val ss = similitudes(hs, ps)
    ranking(ss, umbral, p)
  }
}
