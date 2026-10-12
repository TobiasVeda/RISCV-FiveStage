package FiveStage
import Chisel.MuxCase
import chisel3._
import chisel3.experimental.MultiIOModule

class InstructionFetch extends MultiIOModule {

	//===Don't touch==========================================//
	/**/ val testHarness = IO(								/**/
	/**/	new Bundle {									/**/
	/**/		val IMEMsetup = Input(new IMEMsetupSignals) /**/
	/**/		val PC        = Output(UInt())				/**/
	/**/	}												/**/
	/**/ )													/**/
	//========================================================//


	/**
	 * TODO: Add input signals for handling events such as jumps

	 * TODO: Add output signal for the instruction. 
	 * The instruction is of type Bundle, which means that you must
	 * use the same syntax used in the testHarness for IMEM setup signals
	 * further up.
	 */
	val io = IO(
		new Bundle {
			val freeze = Input(Bool())

			val in = new Bundle {
				val shouldBranch = Input(Bool()) // Might be needed when pipelining IDK
				val branchTarget = Input(UInt(32.W)) // Comes from EX, is branchTarget or this.io.out.PC
			}
			val out = new Bundle {
				val PC = Output(UInt(32.W))
				val instruction = Output(new Instruction)
			}
			
		}
	)
	val IMEM = Module(new IMEM)
	val PC = RegInit(0.U(32.W))


	//===Setup. You should not change this code.==================//
	/**/ IMEM.testHarness.setupSignals := testHarness.IMEMsetup /**/
	/**/ testHarness.PC := IMEM.testHarness.requestedAddress	/**/
	//============================================================//

	/**
	 * TODO: Your code here.
	 *
	 * You should expand on or rewrite the code below.
	 */
	
	io.out.PC := PC
	IMEM.io.instructionAddress := PC // connects PC to IMEM

	// Mux in IF. Alternative is doing the PC+4 in EX, but will probably cause issues when pipelining IDK
//	PC := Mux(
//		io.in.shouldBranch,
//		io.in.branchTarget,
//		PC + 4.U	// iterate PC by 1 full word
//	)
	PC := MuxCase(PC + 4.U, Seq(
			io.freeze -> (PC),	// Check freeze first
			io.in.shouldBranch -> (io.in.branchTarget)
		)
	)

		
	val instruction = Wire(new Instruction)	// instruction "object"
	instruction := IMEM.io.instruction.asTypeOf(new Instruction) // get the next instruction from IMEM as type Instruction
	io.out.instruction := instruction // send out next instruction (to ID)

	
	
	//===Setup. You should not change this code.===//
	/**/ when(testHarness.IMEMsetup.setup) {	 /**/
	/**/ 	PC := 0.U							 /**/
	/**/	instruction := Instruction.NOP		 /**/
	/**/ }										 /**/
	//=============================================//
}
