package FiveStage
import Chisel.MuxLookup
import FiveStage.ImmFormat._
import chisel3._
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
				val PC = Output(UInt(32.W))
				val branchType = Output(UInt(3.W))
				val op1 = Output(UInt(32.W))		// register or PC
				val op2 = Output(UInt(32.W))		// register or immediate
				val operation = Output(UInt(4.W))
				val controlSignals = Output(new ControlSignals)	// round-trip wire
				val writeAddress = Output(UInt(32.W))			// round-trip wire
				val rs2 = Output(UInt(32.W)) // needed for SW in MEM
				val immideate = Output(UInt(32.W)) // needed to calculate branchTarget for branch instructions in EX
			}
		}
	)
	
	val registers = Module(new Registers)
	val decoder = Module(new Decoder)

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

	io.out.PC := io.in.PC
	io.out.controlSignals := decoder.io.controlSignals
	io.out.branchType := decoder.io.branchType
	io.out.operation := decoder.io.ALUop


	val ImmTypeMapping = Seq(
		ITYPE -> io.in.instruction.immediateIType.pad(32).asUInt,
		STYPE -> io.in.instruction.immediateSType.pad(32).asUInt,
		BTYPE -> io.in.instruction.immediateBType.pad(32).asUInt,
		UTYPE -> io.in.instruction.immediateUType.pad(32).asUInt,
		JTYPE -> io.in.instruction.immediateJType.pad(32).asUInt,
		//			ZTYPE -> io.instructionIn.immediateZType.asUInt	//shamt?
	)
	// Not always an immediate. Could be garbage, but won't be used if it is
	val immediate:UInt = MuxLookup(decoder.io.immType, 0.U(32.W), ImmTypeMapping)

	io.out.op1 := Mux(				// determine ALU operand 1 value
		decoder.io.op1Select === 0.U,
		registers.io.readData1, 	// rs1
		io.in.PC,					// PC
	)
	io.out.op2 := Mux(	// determine ALU operand 2 value
		decoder.io.op2Select === 0.U,
		registers.io.readData2,		// rs2
		immediate 					// immediate
	)

	io.out.rs2 := registers.io.readData2 // SW in MEM
	io.out.immideate := immediate 		 // branchTarget in EX

}
