package proyecto

import org.scalameter._
import Similitud._
import SimilitudPar._

/**
 * Programa de arranque.
 *
 * `./gradlew run` corre los dos ejemplos del enunciado.
 * `./gradlew run --args="medir"` corre las mediciones de tiempo con ScalaMeter
 * y las imprime como tablas en formato Markdown.
 */
object App {

  val ejemplo1: Corpus = Vector(
    ("d0", normalizar("el gato duerme en el sofa")),
    ("d1", normalizar("el gato duerme en la alfombra")),
    ("d2", normalizar("la lluvia moja el parque")))

  val ejemplo2: Corpus = Vector(
    ("e0", normalizar("la funcion recursiva termina cuando llega al caso base")),
    ("e1", normalizar("toda funcion recursiva termina cuando llega al caso base")),
    ("e2", normalizar("el paralelismo divide el trabajo en tareas independientes")),
    ("e3", normalizar("el paralelismo divide el trabajo en hilos independientes")))


  // Condiciones de la medición: las mismas que van en el informe.
  val t = 500
  val v = 40
  val k = 4
  val corte = 128
  val umbral = 0.05
  val p = 20
  val tamanos = Vector(50, 100, 200, 400)

  val configuracion = config(
    Key.exec.minWarmupRuns := 3,
    Key.exec.maxWarmupRuns := 6,
    Key.exec.benchRuns := 5,
    Key.verbose := false
  ) withWarmer (new Warmer.Default)

  // Tiempo en milisegundos de evaluar la expresión.
  def tiempo[A](f: => A): Double = (configuracion measure { f }).value

  // Un corpus por tamaño, generado una sola vez: todas las tablas miden
  // sobre los mismos datos.
  lazy val corpus: Map[Int, Corpus] =
    tamanos.map(n => (n, corpusAlAzar(n, t, v))).toMap

  def aceleracion(seq: Double, par: Double): Double = (seq - par) / seq * 100

  def nucleos: Int = Runtime.getRuntime().availableProcessors()

  def condiciones(): Unit = {
    println("Condiciones de la medición")
    println(s"  t = $t, v = $v, k = $k, corte = $corte, umbral = $umbral, p = $p")
    println(s"  núcleos = $nucleos, JVM = ${System.getProperty("java.version")}")
  }

  // Fracción de parejas que sobrevive al índice para varias combinaciones.
  def supervivencia(): Unit = {
    val n = 100
    val totales = n * (n - 1) / 2
    println(s"\nSupervivencia al índice (n = $n, t = $t)")
    println("| v | k | Parejas totales | Candidatas | Supervivencia (%) |")
    println("|---|---|---|---|---|")
    Vector(20, 40, 80).foreach { vocab =>
      val c = corpusAlAzar(n, t, vocab)
      Vector(3, 4, 5).foreach { frag =>
        val cand = parejasCandidatas(indiceInvertido(huellas(c, frag))).length
        val pct = cand * 100.0 / totales
        println(f"| $vocab%d | $frag%d | $totales%d | $cand%d | $pct%.1f |")
      }
    }
  }

  // Tabla 1: la solución directa, secuencial contra paralela.
  def tabla1(): Unit = {
    println("\nTabla 1: directo, secuencial contra paralela")
    println("| Docs n | Secuencial (ms) | Paralela (ms) | Aceleración (%) |")
    println("|---|---|---|---|")
    tamanos.foreach { n =>
      val c = corpus(n)
      val seq = tiempo(detectarDirecto(c, k, umbral, p))
      val par = tiempo(detectarDirectoPar(c, k, umbral, p, corte))
      println(f"| $n%d | $seq%.1f | $par%.1f | ${aceleracion(seq, par)}%.1f |")
    }
  }

  // Tabla 2: los dos algoritmos secuenciales y las parejas que sobreviven.
  def tabla2(): Unit = {
    println("\nTabla 2: directo contra con índice, ambos secuenciales")
    println("| Docs n | Parejas totales | Candidatas | Directo (ms) | Con índice (ms) |")
    println("|---|---|---|---|---|")
    tamanos.foreach { n =>
      val c = corpus(n)
      val totales = n * (n - 1) / 2
      val cand = parejasCandidatas(indiceInvertido(huellas(c, k))).length
      val directo = tiempo(detectarDirecto(c, k, umbral, p))
      val conIndice = tiempo(detectarConIndice(c, k, umbral, p))
      println(f"| $n%d | $totales%d | $cand%d | $directo%.1f | $conIndice%.1f |")
    }
  }

  // Tabla 3: la solución con índice, secuencial contra paralela.
  def tabla3(): Unit = {
    println("\nTabla 3: con índice, secuencial contra paralela")
    println("| Docs n | Con índice (ms) | Con índice paralela (ms) | Aceleración (%) |")
    println("|---|---|---|---|")
    tamanos.foreach { n =>
      val c = corpus(n)
      val seq = tiempo(detectarConIndice(c, k, umbral, p))
      val par = tiempo(detectarConIndicePar(c, k, umbral, p, corte))
      println(f"| $n%d | $seq%.1f | $par%.1f | ${aceleracion(seq, par)}%.1f |")
    }
  }

  // Curva del corte: valores separados por un factor de cuatro.
  def barridoCorte(): Unit = {
    val n = 200
    val c = corpus(n)
    val seqDirecto = tiempo(detectarDirecto(c, k, umbral, p))
    val seqIndice = tiempo(detectarConIndice(c, k, umbral, p))
    println(s"\nCurva del corte (n = $n)")
    println(f"Referencia secuencial: directo = $seqDirecto%.1f ms, con índice = $seqIndice%.1f ms")
    println("| Corte | Directo paralela (ms) | Con índice paralela (ms) |")
    println("|---|---|---|")
    Vector(8, 32, 128, 512, 2048).foreach { cr =>
      val dPar = tiempo(detectarDirectoPar(c, k, umbral, p, cr))
      val iPar = tiempo(detectarConIndicePar(c, k, umbral, p, cr))
      println(f"| $cr%d | $dPar%.1f | $iPar%.1f |")
    }
  }

  // Tabla 4: tiempo de cada etapa, secuencial y paralela, para cada tamaño.
  def tabla4(): Unit = {
    println("\nTabla 4: tiempo de cada etapa (ms)")
    println("| Docs n | Huellas sec. | Huellas par. | Comparación sec. | " +
      "Comparación par. | Índice sec. | Índice par. |")
    println("|---|---|---|---|---|---|---|")
    tamanos.foreach { n =>
      val c = corpus(n)
      val hs = huellas(c, k)
      val ps = parejas(n)
      val tH = tiempo(huellas(c, k))
      val tHPar = tiempo(huellasPar(c, k))
      val tS = tiempo(similitudes(hs, ps))
      val tSPar = tiempo(similitudesPar(hs, ps, corte))
      val tI = tiempo(indiceInvertido(hs))
      val tIPar = tiempo(indiceInvertidoPar(hs))
      println(f"| $n%d | $tH%.1f | $tHPar%.1f | $tS%.1f | $tSPar%.1f | $tI%.1f | $tIPar%.1f |")
    }
  }

  // Etapas de las dos soluciones con n = 400: fracción que no se reparte,
  // medida etapa por etapa (no por diferencia), para la ley de Amdahl.
  def etapas(): Unit = {
    val n = 400
    val c = corpus(n)
    val hs = huellas(c, k)
    val idx = indiceInvertido(hs)
    val cand = parejasCandidatas(idx)
    val ssCand = similitudes(hs, cand)
    val todas = parejas(n)
    val ssTodas = similitudes(hs, todas)

    val tHuellas = tiempo(huellas(c, k))
    val tIndice = tiempo(indiceInvertido(hs))
    val tCand = tiempo(parejasCandidatas(idx))
    val tSimCand = tiempo(similitudes(hs, cand))
    val tRankCand = tiempo(ranking(ssCand, umbral, p))
    val tParejas = tiempo(parejas(n))
    val tSimTodas = tiempo(similitudes(hs, todas))
    val tRankTodas = tiempo(ranking(ssTodas, umbral, p))

    val totalIndice = tHuellas + tIndice + tCand + tSimCand + tRankCand
    val fIndice = (tCand + tRankCand) / totalIndice
    val totalDirecto = tHuellas + tParejas + tSimTodas + tRankTodas
    val fDirecto = (tParejas + tRankTodas) / totalDirecto
    def techo(f: Double): Double = 1 / (f + (1 - f) / nucleos)

    println(s"\nEtapas secuenciales con n = $n (${cand.length} candidatas)")
    println("| Etapa | Tiempo (ms) |")
    println("|---|---|")
    println(f"| huellas | $tHuellas%.1f |")
    println(f"| parejas(n) | $tParejas%.1f |")
    println(f"| similitudes, todas las parejas | $tSimTodas%.1f |")
    println(f"| ranking, todas las mediciones | $tRankTodas%.1f |")
    println(f"| indiceInvertido | $tIndice%.1f |")
    println(f"| parejasCandidatas | $tCand%.1f |")
    println(f"| similitudes, candidatas | $tSimCand%.1f |")
    println(f"| ranking, candidatas | $tRankCand%.1f |")
    val pctDirecto = fDirecto * 100
    val pctIndice = fIndice * 100
    println(f"Directa, no repartido (parejas y ranking): $pctDirecto%.2f %% del total")
    println(f"  techo con $nucleos hilos = ${techo(fDirecto)}%.2f, 1/f = ${1 / fDirecto}%.1f")
    println(f"Con índice, no repartido (candidatas y ranking): $pctIndice%.2f %% del total")
    println(f"  techo con $nucleos hilos = ${techo(fIndice)}%.2f, 1/f = ${1 / fIndice}%.1f")
  }

  def correr(): Unit = {
    condiciones()
    supervivencia()
    tabla1()
    tabla2()
    tabla3()
    tabla4()
    barridoCorte()
    etapas()
  }

  def main(args: Array[String]): Unit = {
    if (args.contains("medir")) correr()
    else {
      println("Ejemplo 1, k = 3, umbral = 0.1")
      println("  directo:    " + detectarDirecto(ejemplo1, 3, 0.1, 10))
      println("  con indice: " + detectarConIndice(ejemplo1, 3, 0.1, 10))

      println("Ejemplo 2, k = 3, umbral = 0.1")
      println("  directo:    " + detectarDirecto(ejemplo2, 3, 0.1, 10))
      println("  con indice: " + detectarConIndice(ejemplo2, 3, 0.1, 10))

      println("Las versiones paralelas, con corte 2")
      println("  directo:    " + detectarDirectoPar(ejemplo2, 3, 0.1, 10, 2))
      println("  con indice: " + detectarConIndicePar(ejemplo2, 3, 0.1, 10, 2))
    }
  }
}