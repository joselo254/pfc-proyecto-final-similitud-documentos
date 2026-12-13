# Conclusiones

**Lo que resultó distinto de lo esperado.** Esperábamos que el índice y el
paralelismo se multiplicaran, y que paralelizar también la construcción del
índice ayudara. Ninguna de las dos cosas ocurrió. Con $n=400$ el índice acelera
6,9 veces la solución directa y el paralelismo 8,5; juntos dieron 13,8 veces,
cuando multiplicados serían unas 59. Además, `indiceInvertidoPar` fue más lenta
que su versión secuencial en todos los tamaños (157,4 contra 92,9 ms con $n=400$),
y con 50 documentos la solución con índice paralela fue incluso más lenta que la
secuencial (34,4 contra 26,4 ms). Tampoco esperábamos que el paralelismo, sin
índice, superara al índice en todos los tamaños medidos en una máquina de 16
hilos. La ventaja se cierra al crecer $n$ (la razón entre sus tiempos pasa de
0,36 con $n=50$ a 0,81 con $n=400$), así que con corpus mayores se esperaría que
el índice lo supere; es una extrapolación, no una medición.

**Qué cambiaríamos.** Mediríamos cada etapa desde el principio y no solo las
soluciones completas: fue al separar las etapas cuando apareció que, una vez que
el índice descarta el 91 % de las parejas, la comparación deja de dominar y lo
que pesa es construir el índice (el 65 % del tiempo paralelo), justo la etapa
cuya versión paralela empeora. Con esa información, `detectarConIndicePar` usaría
el índice secuencial y repartiría solo las comparaciones (por la resta, unos 190
ms en lugar de 255 con $n=400$, una estimación que habría que confirmar), y
buscaríamos una forma de paralelizar `parejasCandidatas`. También probaríamos
cortes menores y más valores de $t$.

**Dónde está el límite.** El índice deja de servir en los extremos de la
fracción de supervivencia: con $v=20$ y $k=3$ sobrevive el 100 % de las parejas y
no ahorra nada, y con $v=80$ y $k=5$ no sobrevive ninguna y no hay nada que
comparar. En el régimen medido, la solución directa paralela está limitada por el
hardware y no por el programa (casi nada se queda en un solo hilo: $f \approx
0{,}02\,\%$), mientras que la solución con índice tiene un techo realista de unas
3 veces porque cerca del 31 % del tiempo secuencial está en etapas que no
aceleran. Con corpus mucho mayores habría que medir memoria, porque cada
documento de 500 palabras aporta casi 500 fragmentos distintos al índice, y el
número de parejas candidatas sigue creciendo con el cuadrado de $n$.

**Qué quedó sin resolver.** Paralelizar `parejasCandidatas` y lograr que
`indiceInvertidoPar` no sea más lenta que la secuencial; comprobar con una
medición, y no por extrapolación, que el índice supera al paralelismo con
$n$ mayores que 400; medir con otros valores de $t$ y en más de una máquina; y
medir por separado la comparación paralela de las parejas candidatas, que en el
informe se estimó de forma proporcional.
