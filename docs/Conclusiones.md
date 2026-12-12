# Conclusiones

La solución desarrollada muestra que el paralelismo y el filtrado por índice
responden a problemas distintos. Comparar todas las parejas fue siempre la
parte más costosa, y `similitudesPar` redujo ese costo de forma clara. Sin
embargo, el índice invertido produjo una mejora más contundente en el régimen
con cerca del 9 % de parejas candidatas: para $n=400$ pasó de 5914,6 ms a
863,4 ms, mientras que el paralelismo directo llegó a 824,7 ms. Las ganancias
no se sumaron por completo porque, al reducirse el número de comparaciones,
cobró importancia la construcción del índice y la generación de huellas.

Las mediciones sugieren que conviene usar la solución directa paralela cuando
el costo de comparar parejas domina y el índice no logra descartar muchas
entradas. Con el índice resulta útil la paralelización de las comparaciones
candidatas, aunque no fue conveniente paralelizar el índice invertido en los
tamaños medidos. Si se repitiera el proyecto, se conservaría el corte bajo
como punto inicial —el corte 8 fue el mejor en la prueba realizada—, pero se
compararían también cortes menores y se aislaría con más detalle el costo de
`fusionar` y el desplazamiento de documentos.

El límite práctico aparece cuando casi todas las parejas sobreviven: con
$v=20$ y $k=3$ el índice deja pasar el 100 % y pierde su ventaja. También
aparece cuando las huellas son de vocabulario muy grande y ya no hay candidatas,
como con $v=400$ y $k=4$, pues el trabajo útil desaparece y la creación de
tareas puede hacer más lenta la solución paralela. Para corpus mucho mayores
sería necesario medir memoria y persistir el índice, porque la generación de
mapas y conjuntos puede volverse el siguiente cuello de botella.
