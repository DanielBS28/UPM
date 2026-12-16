.data
.org	0x100
vector:	.word32	0,0,0,0,0,0,0,0,0,0
.text
daddi	r2,r0,10
daddi	r4,r0,0
daddi	r11,r0,4
daddi	r12,r0,0
etq:	slt r7,r4,r2
beqz	r7,fin
dmul	r12,r11,r4
daddi	r4,r4,1
sw	r4,vector(r12)
j	etq
fin:	halt
