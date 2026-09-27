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
				val PC = Input(UInt(32.W))
				val branchType = Input(UInt(3.W))
				val operation = Input(UInt(4.W))	// operation to be performed
				val op1 = Input(UInt(32.W)) 	// rs1 OR PC. CANNOT be both
				val op2 = Input(UInt(32.W))		// rs2 OR Imm. CANNOT be both
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(32.W)) // rd
				val rs2 = Input(UInt(32.W)) // needed for SW in MEM
				val immideate = Input(UInt(32.W)) // needed to calculate branchTarget for branch instructions
			}
			val out = new Bundle {
				val result = Output(UInt(32.W))
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(32.W))
				val rs2 = Output(UInt(32.W)) // needed for SW in MEM
				val branchTarget = Output(UInt(32.W))	// DOES NOT get sent to MEM
				val shoudlBranch = Output(Bool())		// DOES NOT get sent to MEM
			}
		}
	)

	// ALU operations
	val ALUoperationsMapping = Seq(
		ADD    -> (io.in.op1 + io.in.op2),
		SUB    -> (io.in.op1 - io.in.op2),
		AND    -> (io.in.op1 & io.in.op2),
		OR     -> (io.in.op1 | io.in.op2),
		XOR    -> (io.in.op1 ^ io.in.op2),
		// something something sign-extend
		SLT    -> (io.in.op1.asSInt < io.in.op2.asSInt).asUInt,     // signed compare, widen Bool->UInt
		SLTU   -> (io.in.op1 < io.in.op2).asUInt,                   // unsigned compare, widen Bool->UInt
		SRA    -> (io.in.op1.asSInt >> io.in.op2(4, 0)).asUInt,     // arithmetic shift, sign-extend, only bottom 5 bits of shamt
		SRL    -> (io.in.op1 >> io.in.op2(4, 0)),                   // logical shift, zero-extend, only bottom 5 bits of shamt
		SLL    -> (io.in.op1 << io.in.op2(4, 0))(31, 0),            // logical shift, zero-fill right, truncate to 32b
		COPY_A -> io.in.op1,
		COPY_B -> io.in.op2
	)


	val ALUResult = MuxLookup(io.in.operation, 0.U(32.W), ALUoperationsMapping).asUInt
	io.out.result := Mux(
		io.in.controlSignals.jump,
		io.in.PC + 4.U,
		ALUResult
	)

	// branch type evaluation criteria
	val branchCriteriaMapping = Seq(
		branchType.eq 	-> (ALUResult === 0.U), // 1-1 = 0
		branchType.ne 	-> (ALUResult =/= 0.U), // 2-1 != 0
		branchType.lt 	-> (ALUResult === 1.U), // 1<2 = true
		branchType.ge 	-> (ALUResult === 0.U), // 2<1 = false, 1<1 = false
		branchType.ltu 	-> (ALUResult === 1.U),	// 1<2 = true
		branchType.geu 	-> (ALUResult === 0.U),	// 2<1 = false, 1<1 = false
		branchType.jump -> (true.B),
		branchType.DC	-> (false.B)
	)
	io.out.shoudlBranch :=  MuxLookup(io.in.branchType, false.B, branchCriteriaMapping)

	// branch target
	// Explicitly sets branchTarget as 0 when is not branch/jump. Not actually needed. Correct version below
	io.out.branchTarget := MuxCase(0.U, Seq(							// default 0
			io.in.controlSignals.jump -> (ALUResult), 					// if jump, target is calculated from ALU PC+immediate (op1+op2)
			io.in.controlSignals.branch -> (io.in.PC + io.in.immideate) // if branch, target is PC plus manually wired immediate
		)
	)
	// correct solution
//	io.out.branchTarget := Mux(
//		io.in.controlSignals.branch,
//		io.in.PC + io.in.immideate,
//		ALUResult
//	)

	io.out.controlSignals := io.in.controlSignals
	io.out.writeAddress := io.in.writeAddress
	io.out.rs2 := io.in.rs2
}
