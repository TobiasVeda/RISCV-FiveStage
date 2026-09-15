package FiveStage
import Chisel.MuxLookup
import FiveStage.ImmFormat._
import chisel3._
import chisel3.util.{BitPat, MuxCase}
import chisel3.experimental.MultiIOModule


class InstructionDecode extends MultiIOModule {

	//===Don't touch the test harness====================
	val testHarness = IO(
		new Bundle {
			val registerSetup = Input(new RegisterSetupSignals)
			val registerPeek  = Output(UInt(32.W))

			val testUpdates   = Output(new RegisterUpdates)
		})
	//===================================================


	val io = IO(
		new Bundle {

			val in = new Bundle {
				val instruction = Input(new Instruction)
				val PC = Input(UInt(32.W))
				val writeEnable = Input(Bool())			// round-trip wire
				val writeData = Input(UInt(32.W))		// round-trip wire
				val writeAddress = Input(UInt(32.W))	// round-trip wire
			}
			val out = new Bundle {
				val branchType = Output(UInt(3.W))
				val op1 = Output(UInt(32.W))		// register or PC
				val op2 = Output(UInt(32.W))		// register or immediate
				val operation = Output(UInt(4.W))
				val controlSignals = Output(new ControlSignals)	// round-trip wire
				val writeAddress = Output(UInt(32.W))			// round-trip wire
				val rs2 = Output(UInt(32.W)) // needed for SW in MEM
			}
		}
	)
	
	val registers = Module(new Registers)
	val decoder   = Module(new Decoder)

	//===Setup. You should not change this code.=========
	registers.testHarness.setup := testHarness.registerSetup
	testHarness.registerPeek    := registers.io.readData1
	testHarness.testUpdates     := registers.testHarness.testUpdates
	//===================================================

	/**
	 * TODO: Your code here.
	 */
	
	// Register File
	registers.io.readAddress1 := io.in.instruction.registerRs1 	// register source 1
	registers.io.readAddress2 := io.in.instruction.registerRs2 	// register source 2
	registers.io.writeEnable  := io.in.writeEnable				// passed from later stage (control signal)
	registers.io.writeAddress := io.in.writeAddress 			// register destination, passed from later stage
	registers.io.writeData    := io.in.writeData				// passed from later stage (result)
	
	io.out.writeAddress := io.in.instruction.registerRd // send on detour before going in through io.in.writeAddress
	
	// assumes this fixes all converting with STYPE SW
	decoder.io.instruction := io.in.instruction.asTypeOf(new Instruction)

	io.out.controlSignals := decoder.io.controlSignals
	io.out.branchType := decoder.io.branchType
	io.out.operation := decoder.io.ALUop
	
	io.out.rs2 := registers.io.readData2 // SW in MEM
	
	when((decoder.io.op1Select === 0.U)) {
		// op1Select false -> resgisterRs1 points to a register
		io.out.op1 := registers.io.readData1
	}.otherwise {
		// op1Select true -> resgisterRs1 is the PC
		io.out.op1 := io.in.PC
	}
	when((decoder.io.op2Select === 0.U)) {
		// op2Select false -> resgisterRs2 points to a register
		io.out.op2 := registers.io.readData2
	}.otherwise {
		// op2Select true -> resgisterRs2 is an immediate,
		//  does not have to decode address to value
		
		// TODO
		val ImTypeMapping = Seq(
			ITYPE -> io.in.instruction.immediateIType.pad(32).asUInt,
			STYPE -> io.in.instruction.immediateSType.pad(32).asUInt,
			BTYPE -> io.in.instruction.immediateBType.pad(32).asUInt,
			UTYPE -> io.in.instruction.immediateUType.pad(32).asUInt,
			JTYPE -> io.in.instruction.immediateJType.pad(32).asUInt,
//			ZTYPE -> io.instructionIn.immediateZType.asUInt	//shamt?
		)
		io.out.op2 := MuxLookup(decoder.io.immType, 0.U(32.W), ImTypeMapping)
	}
}
