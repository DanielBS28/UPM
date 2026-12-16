.data
.org    0x100
vector: .word32 0,0,0,0,0,0,0,0,0,0
.text
        daddi r2, r0, 10    ; esto es i < 10
        daddi r4, r0, 0     ; esto es la i 
        daddi r11, r0, 4      ; 4 bytes
        daddi r12, r0, 0     ; 

etq:    slt   r7, r4, r2
        beqz  r7, fin


        dmul  r12, r11, r4; aqui multiplico el valor del primer indice para obtener el desplazameinto
        daddi r5, r4, 1    
        dmul  r13, r11, r5    ; multiplicacion del segundo indice r5 para obtener el desplamiento
        daddi r4, r4, 2    

        sw	r5, vector(r12); desplazamiento del vector(r12) con r12 accediendo a la posición array + desplazamiento
        sw   	r4, vector(r13)  ; desplazamiento del vector(r13) con r13 accediendo a la posición array + desplazamiento

        j     etq
fin:    halt

--- OTROS CODIGOS ---

Opción A: Desenrollado completo (duplicando también dmul, estilo Práctica 3)
Es la versión más mecánica y ya reordenada por fases para separar los dmul de sus sw:

.data
.org    0x100
vector: .word32 0,0,0,0,0,0,0,0,0,0

.text
        daddi r2, r0, 10        ; límite: i < 10
        daddi r4, r0, 0         ; i = 0
        daddi r11, r0, 4        ; tamaño de elemento (4 bytes)
        daddi r12, r0, 0        ; desplazamiento copia 1

etq:    slt   r7, r4, r2
        beqz  r7, fin

        ; FASE 1: Cálculos de desplazamientos e índices (renombrado con r5 y r13)
        dmul  r12, r11, r4      ; r12 = i * 4        (desplazamiento Copia 1)
        daddi r5, r4, 1         ; r5  = i + 1        (valor Copia 1 e índice Copia 2)
        dmul  r13, r11, r5      ; r13 = (i + 1) * 4  (desplazamiento Copia 2)
        daddi r4, r4, 2         ; r4  = i + 2        (valor Copia 2 y nuevo índice)

        ; FASE 2: Escrituras en memoria (alejadas de los dmul)
        sw    r5, vector(r12)   ; vector[i]   = i + 1
        sw    r4, vector(r13)   ; vector[i+1] = i + 2

        j     etq
fin:    halt

Opción B: Aún más eficiente (aprovechando vector+4(r12), como en el ejemplo del guion)Como el segundo elemento siempre está 4 bytes más adelante que el primero, no hace falta un segundo dmul. Usas el mismo r12 sumándole 4 en el desplazamiento del sw, ahorrando 1 multiplicación (y 1 riesgo estructural) por vuelta:   

etq:    slt   r7, r4, r2
        beqz  r7, fin

        dmul  r12, r11, r4      ; r12 = i * 4 (único desplazamiento base)
        daddi r5, r4, 1         ; r5  = i + 1 (valor Copia 1)
        daddi r4, r4, 2         ; r4  = i + 2 (valor Copia 2 y nuevo índice)

        sw    r5, vector(r12)   ; vector[i]   = i + 1
        sw    r4, vector+4(r12) ; vector[i+1] = i + 2

        j     etq
fin:    halt
