(0)   JMP	L1
(1)   FUNC	sq
(2)   FORMAL	x, 0
(3)   MUL	x, x
(4)   RET	(3)
(5)   ENDFUNC	sq
(6)   FUNC	add
(7)   FORMAL	a, 0
(8)   FORMAL	b, 1
(9)   ADD	a, b
(10)   RET	(9)
(11)   ENDFUNC	add
(12)   FUNC	fact
(13)   FORMAL	n, 0
(14)   GE	1, n
(15)   JMPF	(14), L3
(16)   RET	1
(17)   JMP	L2
(18)   LABEL	L3
(19)   SUB	n, 1
(20)   PARAM	(19)
(21)   CALL	fact, 1
(22)   MUL	n, (21)
(23)   RET	(22)
(24)   LABEL	L2
(25)   ENDFUNC	fact
(26)   FUNC	isBig
(27)   FORMAL	n, 0
(28)   GE	n, 10
(29)   JMPF	(28), L5
(30)   RET	true
(31)   JMP	L4
(32)   LABEL	L5
(33)   RET	false
(34)   LABEL	L4
(35)   ENDFUNC	isBig
(36)   FUNC	first
(37)   FORMAL	xs, 0
(38)   LOAD	xs, 0
(39)   RET	(38)
(40)   ENDFUNC	first
(41)   FUNC	hello
(42)   WRITE	"Hello from a function"
(43)   WRITELN
(44)   RET
(45)   ENDFUNC	hello
(46)   LABEL	L1
(47)   DECL	nums, vector[3]:int
(48)   ADDR	nums, 0
(49)   MOV	(48), 7
(50)   ADDR	nums, 1
(51)   MOV	(50), 8
(52)   ADDR	nums, 2
(53)   MOV	(52), 9
(54)   DECL	y, int
(55)   PARAM	3
(56)   CALL	sq, 1
(57)   MOV	y, (56)
(58)   DECL	z, int
(59)   PARAM	y
(60)   PARAM	2
(61)   CALL	add, 2
(62)   MUL	(61), 2
(63)   MOV	z, (62)
(64)   DECL	w, int
(65)   PARAM	2
(66)   CALL	sq, 1
(67)   PARAM	1
(68)   PARAM	1
(69)   CALL	add, 2
(70)   PARAM	(66)
(71)   PARAM	(69)
(72)   CALL	add, 2
(73)   MOV	w, (72)
(74)   DECL	f, int
(75)   PARAM	5
(76)   CALL	fact, 1
(77)   MOV	f, (76)
(78)   DECL	start, int
(79)   PARAM	nums
(80)   CALL	first, 1
(81)   MOV	start, (80)
(82)   CALL	hello, 0
(83)   PARAM	f
(84)   CALL	isBig, 1
(85)   EQ	(84), true
(86)   JMPF	(85), L7
(87)   WRITE	"big: "
(88)   WRITE	f
(89)   WRITELN
(90)   JMP	L6
(91)   LABEL	L7
(92)   WRITE	"small: "
(93)   WRITE	f
(94)   WRITELN
(95)   LABEL	L6
(96)   WRITE	"sq = "
(97)   PARAM	4
(98)   CALL	sq, 1
(99)   WRITE	(98)
(100)   WRITE	" "
(101)   WRITE	"and add = "
(102)   PARAM	1
(103)   PARAM	2
(104)   CALL	add, 2
(105)   WRITE	(104)
(106)   WRITELN
(107)   HALT
(108)   HALT
