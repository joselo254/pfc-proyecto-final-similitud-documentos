# Informe de paralelización

## 1. Estrategia utilizada

`huellasPar` divide el corpus en dos mitades y calcula las huellas de ambas con
`parallel`; es paralelismo de datos. `similitudesPar` divide recursivamente el
vector de parejas hasta alcanzar el corte y resuelve el resto de forma
secuencial. `indiceInvertidoPar` construye el índice de cada mitad en paralelo,
desplaza las posiciones de la mitad derecha y fusiona ambos mapas con unión de
conjuntos.

Las soluciones completas combinan estas estrategias:
`detectarDirectoPar` usa huellas paralelas y comparación paralela de parejas;
`detectarConIndicePar` añade la construcción paralela del índice. La generación
de corpus, el cálculo de Jaccard individual, el filtrado y el ranking no se
dividen en tareas adicionales porque su costo es pequeño frente a la construcción
de huellas o al número de parejas.

## 2. Condiciones de medición

Las mediciones se hicieron con corpus aleatorios reproducibles en cuanto a
estructura y tamaños, usando $t=500$, $v=40$, $k=4$, umbral $0{,}05$ y tope
$20$. Se ejecutaron tres corridas de calentamiento y cinco mediciones por punto;
la tabla usa la mediana de esas cinco mediciones. Los tiempos fueron obtenidos
con `System.nanoTime` y convertidos a milisegundos.

| Parámetro | Valor |
|---|---|
| Procesador | AMD Ryzen 5 3600X |
| Núcleos físicos / hilos lógicos | 6 / 12 |
| Memoria RAM | 12 GB |
| Sistema operativo | Microsoft Windows 11 Enterprise LTSC Evaluation, 64 bits |
| Palabras por documento, `t` | 500 |
| Vocabulario, `v` | 40 |
| Tamaño de fragmento, `k` | 4 |
| Corte principal | 128 |
| Versión de la JVM | OpenJDK 17.0.20.1 |
| Repeticiones | 3 calentamientos y 5 mediciones |

## 3. Medición por tamaño

### Tabla 1: solución directa contra su versión paralela

| Docs `n` | Secuencial (ms) | Paralela (ms) | Aceleración (%) |
|---:|---:|---:|---:|
| 50 | 98,5 | 20,3 | 79,4 |
| 100 | 400,1 | 67,3 | 83,2 |
| 200 | 1511,0 | 219,6 | 85,5 |
| 400 | 5914,6 | 824,7 | 86,1 |

### Tabla 2: soluciones secuenciales y parejas candidatas

| Docs `n` | Parejas totales | Candidatas | Fracción sobreviviente | Directo (ms) | Con índice (ms) |
|---:|---:|---:|---:|---:|---:|
| 50 | 1225 | 125 | 10,2 % | 98,5 | 53,9 |
| 100 | 4950 | 474 | 9,6 % | 400,1 | 120,8 |
| 200 | 19900 | 1794 | 9,0 % | 1511,0 | 308,6 |
| 400 | 79800 | 7153 | 9,0 % | 5914,6 | 863,4 |

La fracción sobreviviente permanece cercana al 9 % en los corpus grandes,
coincidiendo con el régimen anunciado por el enunciado para $v=40$ y $k=4$.

### Tabla 3: solución con índice, secuencial contra paralela

| Docs `n` | Con índice (ms) | Con índice paralela (ms) | Aceleración (%) |
|---:|---:|---:|---:|
| 50 | 53,9 | 52,0 | 3,6 |
| 100 | 120,8 | 97,1 | 19,6 |
| 200 | 308,6 | 201,6 | 34,7 |
| 400 | 863,4 | 440,6 | 48,9 |

La versión paralela se vuelve útil a partir de las entradas medias. En el
corpus de 50 documentos la ganancia es pequeña y variable; al aumentar el
número de parejas candidatas la comparación paralela recupera una parte
importante del trabajo.

## 4. Costos internos

| Docs `n` | Huellas sec. (ms) | Huellas par. (ms) | Comparación sec. (ms) | Comparación par. (ms) | Índice sec. (ms) | Índice par. (ms) |
|---:|---:|---:|---:|---:|---:|---:|
| 50 | 14,2 | 5,6 | 81,9 | 13,9 | 20,2 | 26,9 |
| 100 | 20,9 | 10,3 | 354,0 | 49,5 | 40,4 | 56,6 |
| 200 | 41,9 | 24,5 | 1441,4 | 192,1 | 73,3 | 105,7 |
| 400 | 87,0 | 51,8 | 5772,0 | 762,1 | 152,7 | 217,8 |

El beneficio claro está en `similitudesPar`: reduce el trabajo pesado de las
parejas a 13–14 % de su costo secuencial. `huellasPar` también acelera, aunque
su peso disminuye al crecer el corpus. Por otra parte, `indiceInvertidoPar`
resultó más lento que su versión secuencial en todas las pruebas de esta
máquina. La división del índice en dos tareas y la posterior fusión no
compensan el costo de administración en entradas de este tamaño.

## 5. Selección del corte

Para $n=200$, $t=500$, $v=40$ y $k=4$, se midieron cuatro cortes separados por
factores de cuatro:

| Corte | Comparación paralela (ms) |
|---:|---:|
| 8 | 181,1 |
| 32 | 192,4 |
| 128 | 195,1 |
| 512 | 206,5 |

En esta corrida el corte 8 fue el mejor. No existe una diferencia muy amplia
entre 8 y 128, pero cuando el corte crece demasiado el trabajo se reparte en
pocas tareas y los núcleos quedan menos ocupados. Por el contrario, un corte
de 8 crea más tareas y no presentó una sobrecarga importante en este corpus.

## 6. Influencia de $v$ y $k$

Con $n=200$ y $t=500$, la fracción de parejas candidatas cambió así:

| Vocabulario `v` | Fragmento `k` | Candidatas | Total | Sobrevivencia |
|---:|---:|---:|---:|---:|
| 20 | 3 | 19900 | 19900 | 100,0 % |
| 40 | 3 | 19401 | 19900 | 97,5 % |
| 40 | 4 | 1794 | 19900 | 9,0 % |
| 400 | 4 | 0 | 19900 | 0,0 % |

Con $v=20$ y $k=3$ prácticamente todas las parejas sobreviven, por lo que el
índice aporta poco. Con $v=400$ y $k=4$ desaparecen las candidatas, dejando
solamente una salida vacía en el experimento; en ese régimen no existe trabajo
de comparación que distribuir. El punto medio $v=40$, $k=4$ conserva cerca del
9 % de las parejas y permite comparar las dos versiones.

## 7. Comparación entre índice y paralelismo

Para $n=400$, el índice reduce el trabajo secuencial de 5914,6 ms a 863,4 ms.
Es una aceleración aproximada de 6,85 veces. El paralelismo sobre la solución
directa reduce de 5914,6 ms a 824,7 ms, aproximadamente 7,17 veces. Las dos
mejoras no se multiplican completamente: con índice y paralelismo juntas el
tiempo fue 440,6 ms, frente a 863,4 ms solo con índice. La ganancia adicional
es 1,96 veces.

La razón es que el paralelismo conserva más peso útil donde todavía hay muchas
parejas. Al usar el índice desaparecen casi el 91 % de las parejas y el trabajo
dominante pasa a las etapas de huellas, construcción del índice y organización
del ranking. `indiceInvertidoPar` no fue más rápido en estas mediciones, así que
esa parte serial impide que la segunda aceleración conserve la escala obtenida
en la solución directa.

## 8. Ley de Amdahl

En el corpus de $n=400$, la solución directa tarda 5914,6 ms y su versión
paralela 824,7 ms con 12 hilos lógicos disponibles. El aceleramiento observado
es

```math
S = \frac{5914{,}6}{824{,}7} \approx 7{,}17.
```

Resolviendo la ecuación de Amdahl
$1/S=(1-P)+P/12$, se obtiene una fracción paralelizable aproximada
$P=0{,}939$ y una fracción serial $1-P=0{,}061$. El techo teórico bajo ese
modelo sería

```math
S_{\max}=\frac{1}{0{,}061}\approx 16{,}3.
```

Por tanto el aumento observado no está limitado por una sola ejecución
anormal: queda por debajo del techo teórico de las 12 vías, principalmente por
las etapas que no están repartidas y por el costo de crear tareas. Este cálculo
se basa en el aceleramiento medido entre la solución completa directa y la
paralela, no en una suposición del enunciado.
