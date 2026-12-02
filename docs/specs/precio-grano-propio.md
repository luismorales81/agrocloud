# Precio del grano propio en la ración

Estado: aprobada por el usuario el 18 de noviembre de 2026.

## Regla

El grano propio se valora por kilo, según el método de la empresa:

- Promedio ponderado, o método no informado: costo de las partidas disponibles de ese cultivo, convertido a kilo. Tonelada son 1000 kg. Quintal argentino son 100 kg. Una unidad desconocida no entra en el promedio. Sin partidas utilizables, no hay precio.
- Precio manual: el precio por tonelada de ese cultivo dividido 1000. Un precio manual único de los datos económicos no se aplica a todos los cultivos. Si el cultivo no tiene precio, no hay precio.
- Precio de mercado: el mismo precio por tonelada del cultivo dividido 1000. No hay cotización de pizarra en el sistema. Si el cultivo no tiene precio, no hay precio.

No se usa 0,30 ni 0,35.

Si un ingrediente de grano no tiene precio, el costo calculado de la ración queda vacío. Al listar o abrir una ración sin costo manual, ese costo se vuelve a calcular y se guarda. El reporte y el costo de alimentación del tablero tampoco reutilizan un costo calculado viejo. Si sigue sin precio, ese consumo no se suma.
