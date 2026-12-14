# Informe de paralelización

## 1. Estrategia utilizada

`huellasPar` divide el corpus en dos mitades y calcula las huellas de ambas con
`parallel`; es paralelismo de datos. `similitudesPar` divide recursivamente el
vector de parejas hasta alcanzar el corte y resuelve el resto de forma
secuencial; es paralelismo de tareas, de tipo dividir y vencer. `indiceInvertidoPar`
construye el índice de cada mitad en paralelo, desplaza las posiciones de la
mitad derecha y fusiona ambos mapas con unión de conjuntos.

Las soluciones completas combinan estas estrategias:
`detectarDirectoPar` usa huellas paralelas y comparación paralela de parejas;
`detectarConIndicePar` añade la construcción paralela del índice. No se
paralelizaron la generación de las parejas, el cálculo de Jaccard individual ni
el ranking, porque su costo es mínimo: en la solución directa con $n=400$ la
generación de las parejas y el ranking suman menos de 1 ms de unos 3400 (sección
8). Tampoco se paralelizó `parejasCandidatas`, que cuesta unos 26 ms con
$n=400$ y es la única etapa de la solución con índice que no tiene versión
paralela.

## 2. Condiciones de medición

Las mediciones las produce el programa de `App.scala`, que se ejecuta con
`./gradlew run --args="medir"` y usa la biblioteca ScalaMeter. Para cada tamaño
$n$ se genera una sola vez un corpus aleatorio con `corpusAlAzar`, y las Tablas 1
a 4, la curva del corte y las etapas se miden sobre ese mismo corpus (la tabla
de supervivencia de la sección 6 genera sus propios corpus, uno por vocabulario). Cada punto se mide con ScalaMeter y
`Warmer.Default`, con entre 3 y 6 corridas de calentamiento y 5 corridas de
medición, y se reporta el valor que devuelve `measure`. Solo se varió $n$; $t$
se mantuvo en 500.

| Parámetro | Valor |
|---|---|
| Procesador | AMD Ryzen 7 8700F |
| Núcleos físicos | 8 |
| Hilos lógicos (`availableProcessors`) | 16 |
| Memoria RAM | 16 GB |
| Sistema operativo | Windows 11 Pro |
| Versión de la JVM | 17.0.20.1 |
| Palabras por documento, `t` | 500 |
| Vocabulario, `v` | 40 |
| Tamaño de fragmento, `k` | 4 |
| Umbral y tope | 0,05 y 20 |
| Corte principal | 128 |
| Repeticiones | 3 a 6 calentamientos y 5 mediciones por punto |

El mismo algoritmo aparece medido en más de una tabla, en ejecuciones distintas
(por ejemplo, la solución directa secuencial en las Tablas 1 y 2). Las
diferencias entre esas medidas llegan hasta el 15 % con $n=50$ y hasta el 7 %
con $n=400$; sirven como referencia del ruido de la medición, y diferencias
menores que eso no son significativas.

## 3. Medición por tamaño

Las aceleraciones se calculan como $(T_{seq} - T_{par}) / T_{seq} \cdot 100$ con
los tiempos sin redondear, por lo que pueden diferir en una décima de las que
resultan de las cifras de la tabla.

### Tabla 1: solución directa contra su versión paralela

| Docs `n` | Secuencial (ms) | Paralela (ms) | Aceleración (%) | Factor |
|---:|---:|---:|---:|---:|
| 50 | 68,3 | 9,9 | 85,6 | 6,9 |
| 100 | 228,2 | 30,3 | 86,7 | 7,5 |
| 200 | 872,5 | 110,2 | 87,4 | 7,9 |
| 400 | 3455,3 | 412,9 | 88,1 | 8,4 |

En los cuatro tamaños la versión paralela de la solución directa gana con
claridad, y la ganancia crece con $n$. Casi todo el tiempo está en comparar
parejas, que se reparte bien, y desde $n=50$ ese trabajo ya es suficiente para
compensar el costo de crear tareas.

### Tabla 2: soluciones secuenciales y parejas candidatas

| Docs `n` | Parejas totales | Candidatas | Fracción sobreviviente | Directo (ms) | Con índice (ms) | Factor |
|---:|---:|---:|---:|---:|---:|---:|
| 50 | 1225 | 120 | 9,8 % | 59,1 | 27,5 | 2,1 |
| 100 | 4950 | 445 | 9,0 % | 244,5 | 69,1 | 3,5 |
| 200 | 19900 | 1758 | 8,8 % | 933,9 | 181,5 | 5,1 |
| 400 | 79800 | 7152 | 9,0 % | 3523,4 | 509,5 | 6,9 |

La fracción sobreviviente se mantiene cerca del 9 %, que es el régimen que
anuncia el enunciado para $t=500$, $v=40$ y $k=4$. El índice descarta cerca del
91 % de las parejas y la ganancia crece con $n$: de 2,1 veces con 50 documentos a
6,9 veces con 400.

### Tabla 3: solución con índice, secuencial contra paralela

| Docs `n` | Con índice (ms) | Con índice paralela (ms) | Aceleración (%) | Factor |
|---:|---:|---:|---:|---:|
| 50 | 26,4 | 34,4 | −30,5 | 0,8 |
| 100 | 72,2 | 55,9 | 22,5 | 1,3 |
| 200 | 174,0 | 119,3 | 31,4 | 1,5 |
| 400 | 546,0 | 254,6 | 53,4 | 2,1 |

Aquí está la sorpresa del enunciado. Con 50 documentos la versión paralela es
**más lenta** que la secuencial (34,4 contra 26,4 ms): el trabajo repartido es
tan poco que la creación de tareas y la construcción paralela del índice cuestan
más de lo que ahorran. La ganancia aparece desde $n=100$ y crece hasta 2,1 veces
con $n=400$, muy por debajo de las 8,4 veces de la solución directa (Tabla 1). La
sección 7 explica por qué.

## 4. Costos internos

**Tabla 4.** Tiempo de cada etapa, secuencial y paralela (ms).

| Docs `n` | Huellas sec. | Huellas par. | Comparación sec. | Comparación par. | Índice sec. | Índice par. |
|---:|---:|---:|---:|---:|---:|---:|
| 50 | 3,6 | 3,2 | 53,3 | 5,8 | 5,8 | 13,2 |
| 100 | 7,5 | 6,0 | 190,7 | 22,2 | 16,1 | 31,4 |
| 200 | 14,7 | 13,1 | 822,4 | 91,5 | 40,6 | 70,1 |
| 400 | 30,8 | 24,2 | 3333,4 | 385,3 | 92,9 | 157,4 |

- **Comparación de parejas.** `similitudesPar` reduce la etapa al 11–12 % de su
  costo secuencial (entre 8,6 y 9,2 veces). Es el beneficio claro de la
  paralelización.
- **Huellas.** `huellasPar` acelera solo entre 1,1 y 1,3 veces. Como reparte el
  corpus en solo dos mitades, su límite es 2×, y además la etapa es barata (30,8
  ms con $n=400$), de modo que pesa poco en el total.
- **Índice.** `indiceInvertidoPar` resultó **más lento** que `indiceInvertido` en
  todos los tamaños: 2,3 veces más lento con $n=50$ y 1,7 veces con $n=400$ (157,4
  contra 92,9 ms). Dividir el corpus en dos mitades, desplazar las posiciones de la
  derecha y fusionar los mapas cuesta más que construir el índice de una vez. La
  diferencia con $n=400$ es de 64,5 ms.

## 5. Selección del corte

Con $n=200$, $t=500$, $v=40$ y $k=4$ se midieron cinco cortes separados por
factores de cuatro. Las referencias secuenciales son 908,4 ms para la solución
directa y 176,4 ms para la solución con índice.

| Corte | Directo paralela (ms) | Con índice paralela (ms) |
|---:|---:|---:|
| 8 | 98,1 | 117,3 |
| 32 | 98,4 | 118,2 |
| 128 | 99,3 | 121,1 |
| 512 | 109,0 | 137,1 |
| 2048 | 104,7 | 195,4 |

El mejor corte es 8, pero entre 8 y 128 la diferencia es del 1,2 % en la solución
directa y del 3,2 % con índice, dentro del ruido de la medición (sección 2). Por
eso se conservó 128 en las tablas: da casi el mismo tiempo con muchas menos
tareas. Con la solución directa, un corte de 8 crea unas 4000 hojas y uno de 128
unas 250, y el tiempo es casi igual: el costo de crear una tarea es pequeño
frente al de comparar unas decenas de parejas. A partir de 512 el tiempo sube
(11 % con la solución directa y 17 % con índice respecto del corte 8) porque
quedan pocas tareas para los núcleos disponibles.

El corte 2048 muestra un efecto distinto con la solución con índice: como solo
hay 1758 parejas candidatas, el corte es mayor que el vector y las comparaciones
se hacen en un solo hilo. La versión paralela tarda 195,4 ms, **más que la
secuencial** (176,4 ms), porque conserva el costo extra de `indiceInvertidoPar` y
no obtiene ninguna ganancia en las comparaciones.

## 6. Influencia de $v$ y $k$

Fracción de parejas que sobreviven al índice, con $n=100$ ($4950$ parejas) y
$t=500$:

| `v` | `k` | Candidatas | Sobrevivencia |
|---:|---:|---:|---:|
| 20 | 3 | 4950 | 100,0 % |
| 20 | 4 | 3855 | 77,9 % |
| 20 | 5 | 347 | 7,0 % |
| 40 | 3 | 4843 | 97,8 % |
| 40 | 4 | 433 | 8,7 % |
| 40 | 5 | 10 | 0,2 % |
| 80 | 3 | 1898 | 38,3 % |
| 80 | 4 | 27 | 0,5 % |
| 80 | 5 | 0 | 0,0 % |

La probabilidad de que dos documentos compartan un fragmento cae al subir $k$ o
$v$, como anticipa el enunciado. Con $v=20$ y $k=3$ sobreviven todas las parejas
y el índice no ahorra nada; con $v=80$ y $k=5$ no sobrevive ninguna y no hay nada
que comparar. El régimen interesante, entre el 5 % y el 80 %, incluye
$(v,k) = (20,4)$, $(20,5)$, $(40,4)$ y $(80,3)$. Se trabajó con $v=40$ y $k=4$
porque conserva cerca del 9 % de las parejas.

## 7. Comparación entre índice y paralelismo, y si las ganancias se acumulan

Tiempos de las cuatro soluciones (ms), tomados de las Tablas 1 a 3: la directa y
la de índice secuenciales son las de la Tabla 2, la directa paralela es la de la
Tabla 1 y la de índice paralela es la de la Tabla 3.

| Docs `n` | Directo sec. | Con índice sec. | Directo par. | Con índice par. |
|---:|---:|---:|---:|---:|
| 50 | 59,1 | 27,5 | 9,9 | 34,4 |
| 100 | 244,5 | 69,1 | 30,3 | 55,9 |
| 200 | 933,9 | 181,5 | 110,2 | 119,3 |
| 400 | 3523,4 | 509,5 | 412,9 | 254,6 |

**Cuál de los dos cambios rinde más.** En esta máquina, con 16 hilos, el
paralelismo rinde más que el índice en todos los tamaños: la solución directa
paralela tarda menos que la solución con índice secuencial (9,9 contra 27,5 ms
con $n=50$ y 412,9 contra 509,5 ms con $n=400$). Pero la ventaja se cierra:
la razón entre ambos tiempos pasa de 0,36 con $n=50$ a 0,81 con $n=400$. El
índice mejora más rápido al crecer $n$, y con corpus mayores se esperaría que
supere al paralelismo; es una extrapolación, no una medición.

**Si las ganancias se acumulan.** Solo en parte. Con $n=400$, sobre la misma base
de 3523,4 ms, el índice acelera 6,9 veces, el paralelismo 8,5 veces y los dos
juntos 13,8 veces. Si las ganancias se multiplicaran, serían unas 59 veces. Usar
ambos sí es lo mejor con $n=400$ (254,6 ms, contra 412,9 ms del paralelismo
solo), pero con $n \le 200$ conviene el paralelismo sin índice, y con $n=50$ la
combinación es incluso más lenta que la secuencial con índice.

**A dónde se fue el trabajo.** Las etapas secuenciales de la solución con índice
con $n=400$ son:

| Etapa | Secuencial (ms) | % | Paralela (ms) | % |
|---|---:|---:|---:|---:|
| huellas | 30,1 | 6 | 24,2 | 10 |
| índice invertido | 92,9 | 20 | 157,4 | 65 |
| `parejasCandidatas` | 26,0 | 5 | 26,0 | 11 |
| comparación de candidatas | 326,8 | 69 | ≈ 34,5 | 14 |
| ranking | 0,0 | 0 | 0,0 | 0 |
| **Suma de etapas** | **475,8** | | **≈ 242,1** | |

Los tiempos de esta tabla se midieron en una ejecución aparte de la de la
Tabla 4 (la función `etapas()` de `App.scala`, que vuelve a medir cada etapa), por
lo que pueden diferir de ella en una o dos décimas. Por ejemplo, las huellas con
$n=400$ aparecen con 30,1 ms aquí y con 30,8 ms en la Tabla 4: es ruido de medición
(sección 2), no un error de transcripción. Las columnas paralelas de huellas
(24,2 ms) e índice (157,4 ms) se tomaron de la Tabla 4.

Los tiempos secuenciales y los de las etapas paralelas de huellas e índice salen
de las mediciones; la comparación paralela de candidatas es una estimación
proporcional ($385{,}3 \cdot 7152/79800$) porque no se midió por separado. La
suma de etapas paralelas (≈ 242 ms) es coherente con los 254,6 ms de la Tabla 3.

Al descartar el índice el 91 % de las parejas, la comparación, que era el 69 % del
tiempo, baja a un 14 % del tiempo paralelo. Lo que domina entonces es la
**construcción del índice, el 65 % del tiempo**, y es justamente la etapa cuya
versión paralela es más lenta que la secuencial. Las etapas de huellas e índice
solo se reparten en dos mitades, `parejasCandidatas` no se reparte, y la
comparación, que sí se reparte bien, ya casi no pesa. Por eso la aceleración que
traía el paralelismo en la solución directa (8,4 veces) se reduce a 2,1 veces con
índice. Si `detectarConIndicePar` usara el índice secuencial, el tiempo con
$n=400$ sería de unos 190 ms (254,6 − 157,4 + 92,9, una estimación), es decir,
unas 2,9 veces menos que la secuencial con índice.

## 8. Ley de Amdahl

Si una fracción $f$ del tiempo secuencial no se reparte, la aceleración posible
con $N$ procesadores es

```math
S(N) = \frac{1}{f + \dfrac{1-f}{N}}, \qquad S(N) < \frac{1}{f}.
```

**De dónde sale $f$.** No se deduce de la aceleración medida: eso haría que el
modelo reprodujera lo medido por construcción y no habría nada que contrastar. Se
calcula con los tiempos secuenciales de cada etapa para $n=400$, medidos por
separado por el programa de `App.scala` (tabla de la sección 7). Las tablas de
este informe reportan la reducción porcentual del tiempo; Amdahl usa el factor
$S = T_{seq}/T_{par}$ (por ejemplo, una reducción de 88,1 % equivale a
$S \approx 8{,}4$).

### 8.1 Solución directa

Lo único que no se reparte son la generación de las parejas (0,4 ms) y el ranking
(0,2 ms), de unos 3445 ms en total: $f \approx 0{,}02\,\%$. Con $f$ tan pequeña, el
techo teórico es enorme y lo que limita la aceleración es el hardware:

```math
S(8) \approx 8{,}0, \qquad S(16) \approx 16{,}0, \qquad \frac{1}{f} \approx 5500
```

La aceleración medida con $n=400$ fue $3455{,}3 / 412{,}9 \approx 8{,}4$, y la etapa
de comparación sola alcanzó entre 8,6 y 9,2 veces (Tabla 4). Resolviendo
$S(N) = 8{,}4$ para $N$, el resultado equivale a usar unos 8,4 procesadores de los
16 hilos lógicos. Es el resultado esperado en una CPU de 8 núcleos físicos con dos
hilos cada uno (el Ryzen 7 8700F de la máquina de medición): el segundo hilo de
cada núcleo comparte sus unidades de ejecución y aporta poco, de modo que se
alcanza algo más de 8 veces y no 16. Lo que se midió no está limitado por una
parte secuencial del programa, sino por los núcleos físicos disponibles.

### 8.2 Solución con índice

La fracción que no se reparte, medida por etapas, es la de `parejasCandidatas` y
el ranking: 26,0 de 475,8 ms, $f \approx 5{,}5\,\%$.

```math
S(16) = \frac{1}{0{,}055 + 0{,}945/16} \approx 8{,}8, \qquad \frac{1}{f} \approx 18{,}3
```

Lo medido fue $546{,}0/254{,}6 \approx 2{,}1$, muy por debajo de ese techo. La razón
es que ese $f$ solo cuenta lo que **no tiene** versión paralela, y deja afuera lo
que sí la tiene pero **no se acelera**: `huellasPar` solo reparte en dos mitades e
`indiceInvertidoPar` es más lenta que la secuencial. Si se toma como no repartido
todo lo que no se acelera (huellas, índice y candidatas: $30{,}1 + 92{,}9 + 26{,}0 = 149{,}0$
ms de 475,8), la fracción efectiva es $f_{ef} \approx 31\,\%$:

```math
S(16) = \frac{1}{0{,}313 + 0{,}687/16} \approx 2{,}8, \qquad \frac{1}{f_{ef}} \approx 3{,}2
```

El techo realista de esta implementación con índice es entonces de unas 3 veces
aun con infinitos procesadores, y lo medido (2,1 veces) queda por debajo del techo
de 16 hilos (2,8). Para acercarse a las 8,8 veces habría que repartir
`parejasCandidatas` y hacer que el índice paralelo deje de ser más lento que el
secuencial..