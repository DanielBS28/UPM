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
