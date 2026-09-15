package FiveStage
import Chisel.MuxLookup
import FiveStage.ALUOps._
import chisel3._
import chisel3.util.{BitPat, MuxCase}
import chisel3.experimental.MultiIOModule


class Execute extends MultiIOModule {

	
	val io = IO(
		new Bundle {
			val in = new Bundle {
				val operation = Input(UInt(4.W))	// operation to be performed
				val op1 = Input(UInt(32.W)) 	// rs1 OR PC. CANNOT be both
				val op2 = Input(UInt(32.W))		// rs2 OR Imm. CANNOT be both
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(32.W)) // rd?
				val rs2 = Input(UInt(32.W)) // needed for SW in MEM
			}
			val out = new Bundle {
				val result = Output(UInt(32.W))
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(32.W))
				val rs2 = Output(UInt(32.W)) // needed for SW in MEM
			}
		}
	)


//	val ALUoperationsMapping = Seq(
//		ADD -> (io.in.op1 + io.in.op2),
//		SUB -> (io.in.op1 - io.in.op2),
//		AND -> (io.in.op1 & io.in.op2),
//		OR -> (io.in.op1 | io.in.op2),
//		XOR -> (io.in.op1 ^ io.in.op2),
//		SLT -> (io.in.op1 < io.in.op2), 	// signed
//		SLTU -> (io.in.op1 < io.in.op2), 	// unsigned
//		SRA -> (io.in.op1 >> io.in.op2), 	// arithmetic
//		SRL -> (io.in.op1 >> io.in.op2),	// logical
//		SLL -> (io.in.op1 << io.in.op2),	// logical
//		COPY_A -> (io.in.op1),
//		COPY_B -> (io.in.op2)
//	)
	val ALUoperationsMapping = Seq(
		ADD    -> (io.in.op1 + io.in.op2),
		SUB    -> (io.in.op1 - io.in.op2),
		AND    -> (io.in.op1 & io.in.op2),
		OR     -> (io.in.op1 | io.in.op2),
		XOR    -> (io.in.op1 ^ io.in.op2),
		// something something sign-extend
		SLT    -> (io.in.op1.asSInt < io.in.op2.asSInt).asUInt,     // signed compare, widen Bool->UInt
		SLTU   -> (io.in.op1 < io.in.op2).asUInt,                    // unsigned compare, widen Bool->UInt
		SRA    -> (io.in.op1.asSInt >> io.in.op2(4, 0)).asUInt,      // arithmetic shift, sign-extend, only bottom 5 bits of shamt
		SRL    -> (io.in.op1 >> io.in.op2(4, 0)),                    // logical shift, zero-extend, only bottom 5 bits of shamt
		SLL    -> (io.in.op1 << io.in.op2(4, 0))(31, 0),             // logical shift, zero-fill right, truncate to 32b
		COPY_A -> io.in.op1,
		COPY_B -> io.in.op2
	)
	
	io.out.result := MuxLookup(io.in.operation, 0.U(32.W), ALUoperationsMapping)
	io.out.controlSignals := io.in.controlSignals
	io.out.writeAddress := io.in.writeAddress
	io.out.rs2 := io.in.rs2
}
