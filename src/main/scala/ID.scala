package FiveStage
import Chisel.MuxLookup
import FiveStage.ImmFormat._
import chisel3._
import chisel3.experimental.MultiIOModule



class InstructionDecode extends MultiIOModule {

	//===Don't touch the test harness=================================//
	/**/ val testHarness = IO(										/**/
	/**/	new Bundle {											/**/
	/**/		val registerSetup = Input(new RegisterSetupSignals) /**/
	/**/		val registerPeek = Output(UInt(32.W))				/**/
	/**/		val testUpdates = Output(new RegisterUpdates)		/**/
	/**/ })															/**/
	//================================================================//


	val io = IO(
		new Bundle {

			val in = new Bundle {
				val instruction = Input(new Instruction)
				val PC = Input(UInt(32.W))
				val RTWwriteEnable = Input(Bool())			// round-trip wire. Also enables write-through
				val RTWwriteData = Input(UInt(32.W))		// round-trip wire. Also enables write-through
				val RTWwriteAddress = Input(UInt(5.W))		// round-trip wire. Also enables write-through
			}
			val out = new Bundle {
				val branchType = Output(UInt(3.W))
				val operation = Output(UInt(4.W))
				val controlSignals = Output(new ControlSignals)	// round-trip wire
				val writeAddress = Output(UInt(5.W))			// round-trip wire
				val op1Select = Output(Bool())
				val op2Select = Output(Bool())
				val rs1 = Output(UInt(32.W))
				val rs2 = Output(UInt(32.W))
				val rs1Address = Output(UInt(5.W))
				val rs2Address = Output(UInt(5.W))
				val PC = Output(UInt(32.W))
				val immediate = Output(UInt(32.W))

				val RTWwriteEnable = Output(Bool())			// send to EX forwarding unit only
				val RTWwriteData = Output(UInt(32.W))		// send to EX forwarding unit only
				val RTWwriteAddress = Output(UInt(5.W))		// send to EX forwarding unit only
			}
		}
	)
	
	val registers = Module(new Registers)
	val decoder = Module(new Decoder)

	//===Setup. You should not change this code.========================//
	/**/ registers.testHarness.setup := testHarness.registerSetup	  /**/
	/**/ testHarness.registerPeek := registers.io.readData1			  /**/
	/**/ testHarness.testUpdates := registers.testHarness.testUpdates /**/
	//==================================================================//

	/**
	 * TODO: Your code here.
	 */
	
	// Register File
	registers.io.readAddress1 := io.in.instruction.registerRs1 	// register source 1
	registers.io.readAddress2 := io.in.instruction.registerRs2 	// register source 2
	registers.io.writeEnable  := io.in.RTWwriteEnable			// passed from later stage (control signal)
	registers.io.writeAddress := io.in.RTWwriteAddress 			// register destination, passed from later stage
	registers.io.writeData    := io.in.RTWwriteData				// passed from later stage (result)
	
	io.out.writeAddress := io.in.instruction.registerRd // send on detour before going in through io.in.writeAddress

	decoder.io.instruction := io.in.instruction.asTypeOf(new Instruction)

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

	io.out.op1Select := decoder.io.op1Select === 1.U
	io.out.op2Select := decoder.io.op2Select === 1.U
	io.out.rs1Address := io.in.instruction.registerRs1
	io.out.rs2Address := io.in.instruction.registerRs2
	io.out.PC := io.in.PC
	io.out.immediate := immediate

	io.out.rs1 := Mux(
		io.in.instruction.registerRs1 === io.in.RTWwriteAddress && io.in.RTWwriteEnable && io.in.RTWwriteAddress =/= 0.U,
		io.in.RTWwriteData,
		registers.io.readData1
	)
	io.out.rs2 := Mux(
		io.in.instruction.registerRs2 === io.in.RTWwriteAddress && io.in.RTWwriteEnable && io.in.RTWwriteAddress =/= 0.U,
		io.in.RTWwriteData,
		registers.io.readData2
	)

	// Forward to EX. Needed if dependant instruction leaves WB before it can read it.
	io.out.RTWwriteEnable := RegNext(io.in.RTWwriteEnable)
	io.out.RTWwriteData := RegNext(io.in.RTWwriteData)
	io.out.RTWwriteAddress := RegNext(io.in.RTWwriteAddress)
}
