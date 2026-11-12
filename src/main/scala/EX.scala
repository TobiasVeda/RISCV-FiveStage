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
				val branchType = Input(UInt(3.W))
				val operation = Input(UInt(4.W))	// operation to be performed
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(5.W)) // rd
				val op1Select = Input(Bool())
				val op2Select = Input(Bool())
				val rs1 = Input(UInt(32.W))
				val rs2 = Input(UInt(32.W))
				val rs1Address = Input(UInt(5.W))
				val rs2Address = Input(UInt(5.W))
				val PC = Input(UInt(32.W))
				val immediate = Input(UInt(32.W))

				// Forwarding unit
				val dataMEM = Input(UInt(32.W)) // ALUResult from MEM
				val addressMEM = Input(UInt(32.W)) // writeAddress from MEM
				val regWriteMEM = Input(Bool())
				val dataWB = Input(UInt(32.W)) // ALUResult from WB
				val addressWB = Input(UInt(32.W)) // writeAddress from WB
				val regWriteWB = Input(Bool())
				val isLoad = Input(Bool())	// need to stall if dependent on load
			}
			val out = new Bundle {
				val result = Output(UInt(32.W))
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(5.W))
				val rs2 = Output(UInt(32.W))			// Needed in MEM for sw
				val branchTarget = Output(UInt(32.W))	// DOES NOT get sent to MEM. Goes to IF
				val shoudlBranch = Output(Bool())		// DOES NOT get sent to MEM. Goes to IF
				val shouldFreeze = Output(Bool())		// DOES NOT get sent to EXBarrier, must prevent the pipeline to progress
				val shouldBubble = Output(Bool())		// DOES NOT get sent to EXBarrier
			}
		}
	)




	// === FORWARDING UNIT===
	val shouldFreeze1 =
		!io.in.op1Select &&
			io.in.rs1Address === io.in.addressMEM &&
			io.in.regWriteMEM &&
			io.in.isLoad &&
			io.in.rs1Address =/= 0.U
	val shouldFreeze2 =
		(!io.in.op2Select || io.in.controlSignals.memWrite) && // SW is a dumb instruction :(
			io.in.rs2Address === io.in.addressMEM &&
			io.in.regWriteMEM &&
			io.in.isLoad &&
			io.in.rs2Address =/= 0.U
	val shouldFreeze = shouldFreeze1 || shouldFreeze2

	// If an instruction depends on a lw in MEM and sub in WB, a freeze occurs. lw is moved to WB, and sub to ID.
	// rd is not available to EX unless we store it for one cycle
	val prevAddressWB = RegNext(io.in.addressWB)
	val prevRegWriteWB = RegNext(io.in.regWriteWB)
	val prevDataWB = RegNext(io.in.dataWB)

	val rs1 = MuxCase(io.in.rs1, Seq( // Forwarding unit for op1 to prevent RAW hazard
			(io.in.rs1Address === io.in.addressMEM && io.in.regWriteMEM && io.in.rs1Address =/= 0.U) -> (io.in.dataMEM), // Check if register is in MEM,
			(io.in.rs1Address === io.in.addressWB && io.in.regWriteWB && io.in.rs1Address =/= 0.U) -> (io.in.dataWB),	 // then check if is in WB.
			(io.in.rs1Address === prevAddressWB && prevRegWriteWB && io.in.rs1Address =/= 0.U) -> (prevDataWB) 			 // Also need to check prev WB.
		)																												 // Default is to use from ID
	)
	val rs2 = MuxCase(io.in.rs2, Seq( // Forwarding unit for op2 to prevent RAW hazard
			(io.in.rs2Address === io.in.addressMEM && io.in.regWriteMEM && io.in.rs2Address =/= 0.U) -> (io.in.dataMEM), // Check if register is in MEM,
			(io.in.rs2Address === io.in.addressWB && io.in.regWriteWB && io.in.rs2Address =/= 0.U) -> (io.in.dataWB),	 // then check if is in WB.
			(io.in.rs2Address === prevAddressWB && prevRegWriteWB && io.in.rs2Address =/= 0.U) -> (prevDataWB),			 // Also need to check prev WB.
		)																												 // Default is to use from ID
	)
	// === FORWARDING UNIT ===


	// === ARITHMETIC LOGIC UNIT ===
	// determine ALU operand 1 value
	val op1 = Mux(
		io.in.op1Select,
		io.in.PC,
		rs1
	)
	// determine ALU operand 2 value
	val op2 = Mux(
		io.in.op2Select,
		io.in.immediate,
		rs2
	)
	// ALU operations
	val ALUoperationsMapping = Seq(
		ADD    -> (op1 + op2),
		SUB    -> (op1 - op2),
		AND    -> (op1 & op2),
		OR     -> (op1 | op2),
		XOR    -> (op1 ^ op2),
		// something something sign-extend
		SLT    -> (op1.asSInt < op2.asSInt).asUInt,     // signed compare, widen Bool->UInt
		SLTU   -> (op1 < op2).asUInt,                   // unsigned compare, widen Bool->UInt
		SRA    -> (op1.asSInt >> op2(4, 0)).asUInt,     // arithmetic shift, sign-extend, only bottom 5 bits of shamt
		SRL    -> (op1 >> op2(4, 0)),                   // logical shift, zero-extend, only bottom 5 bits of shamt
		SLL    -> (op1 << op2(4, 0))(31, 0),            // logical shift, zero-fill right, truncate to 32b
		COPY_A -> op1,
		COPY_B -> op2,
		DC -> 0.U
	)
	val ALUResult = MuxLookup(io.in.operation, 0.U(32.W), ALUoperationsMapping).asUInt
	// === ARITHMETIC LOGIC UNIT ===

	
	// === BRANCH CALCULATOR ===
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
	val shouldBranch = MuxLookup(io.in.branchType, false.B, branchCriteriaMapping)

	// branch target
	// Explicitly sets branchTarget as 0 when is not branch/jump. Not actually needed. "Correct" version below
	val branchTarget = MuxCase(0.U, Seq(							// default 0
			io.in.controlSignals.jump -> (ALUResult), 					// if jump, target is calculated from ALU PC+immediate (op1+op2)
			io.in.controlSignals.branch -> (io.in.PC + io.in.immediate) // if branch, target is PC plus manually wired immediate
		)
	)
	// "correct" solution
//	io.out.branchTarget := Mux(
//		io.in.controlSignals.branch,
//		io.in.PC + io.in.immidiate,
//		ALUResult
//	)
	// === BRANCH CALCULATOR ===


	io.out.result := Mux(
		io.in.controlSignals.jump,
		io.in.PC + 4.U, // return address
		ALUResult
	)
	io.out.controlSignals := io.in.controlSignals
	io.out.writeAddress := io.in.writeAddress
	io.out.rs2 := rs2
	io.out.shoudlBranch := shouldBranch
	io.out.branchTarget := branchTarget
	io.out.shouldFreeze := shouldFreeze
	io.out.shouldBubble := shouldBranch && !shouldFreeze

	// send inert signals when freezing
	when(shouldFreeze) {
		io.out.result := 0.U
		io.out.controlSignals := ControlSignals.nop
		io.out.writeAddress := 0.U
		io.out.rs2 := 0.U
		io.out.branchTarget := 0.U
		io.out.shoudlBranch := false.B
	}
}
