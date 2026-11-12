package FiveStage

import chisel3._
import chisel3.core.Input
import chisel3.experimental.MultiIOModule
import chisel3.experimental._


class CPU extends MultiIOModule {

	//===========================================================//
	/**/ val testHarness = IO(								   /**/
	/**/	new Bundle {									   /**/
	/**/		val setupSignals = Input(new SetupSignals)	   /**/
	/**/		val testReadouts = Output(new TestReadouts)	   /**/
	/**/		val regUpdates   = Output(new RegisterUpdates) /**/
	/**/		val memUpdates   = Output(new MemUpdates)	   /**/
	/**/		val currentPC    = Output(UInt(32.W))		   /**/
	/**/	}												   /**/
	/**/ )													   /**/
	//===========================================================//

	/**
	 You need to create the classes for these yourself
	 */
	val IFBarrier  = Module(new IFBarrier)
	val IDBarrier  = Module(new IDBarrier)
	val EXBarrier  = Module(new EXBarrier)
	val MEMBarrier = Module(new MEMBarrier)

	val ID  = Module(new InstructionDecode)
	val IF  = Module(new InstructionFetch)
	val EX  = Module(new Execute)
	val MEM = Module(new MemoryFetch)
	val WB  = Module(new Writeback)


	//===Setup. You should not change this code.====================================//
	/**/ IF.testHarness.IMEMsetup := testHarness.setupSignals.IMEMsignals		  /**/
	/**/ ID.testHarness.registerSetup := testHarness.setupSignals.registerSignals /**/
	/**/ MEM.testHarness.DMEMsetup := testHarness.setupSignals.DMEMsignals	 	  /**/
	/**/ testHarness.testReadouts.registerRead := ID.testHarness.registerPeek	  /**/
	/**/ testHarness.testReadouts.DMEMread := MEM.testHarness.DMEMpeek			  /**/
	//===spying stuff===============================================================//
	/**/ testHarness.regUpdates := ID.testHarness.testUpdates					  /**/
	/**/ testHarness.memUpdates := MEM.testHarness.testUpdates 					  /**/
	/**/ testHarness.currentPC := IF.testHarness.PC			   					  /**/
	//==============================================================================//

	/**
	 TODO: Your code here
	 */



	//==================
	// === PIPELINE ===

	// IF -> IFBarrier -> ID
	IFBarrier.io.in := IF.io.out

	ID.io.in.instruction := IFBarrier.io.out.instruction
	ID.io.in.PC := IFBarrier.io.out.PC

	// ID -> IDBarrier -> EX
	IDBarrier.io.in := ID.io.out

	EX.io.in.branchType := IDBarrier.io.out.branchType
	EX.io.in.operation := IDBarrier.io.out.operation
	EX.io.in.controlSignals := IDBarrier.io.out.controlSignals
	EX.io.in.writeAddress := IDBarrier.io.out.writeAddress
	EX.io.in.op1Select := IDBarrier.io.out.op1Select
	EX.io.in.op2Select := IDBarrier.io.out.op2Select
	EX.io.in.rs1 := IDBarrier.io.out.rs1
	EX.io.in.rs2 := IDBarrier.io.out.rs2
	EX.io.in.rs1Address := IDBarrier.io.out.rs1Address
	EX.io.in.rs2Address := IDBarrier.io.out.rs2Address
	EX.io.in.PC := IDBarrier.io.out.PC
	EX.io.in.immediate := IDBarrier.io.out.immediate

	// EX -> EXBarrier -> MEM
	EXBarrier.io.in.result := EX.io.out.result
	EXBarrier.io.in.controlSignals := EX.io.out.controlSignals
	EXBarrier.io.in.writeAddress := EX.io.out.writeAddress
	EXBarrier.io.in.rs2 := EX.io.out.rs2
	EXBarrier.io.in.branchTarget := EX.io.out.branchTarget
	EXBarrier.io.in.shoudlBranch := EX.io.out.shoudlBranch

	MEM.io.in.result := EXBarrier.io.out.result
	MEM.io.in.controlSignals := EXBarrier.io.out.controlSignals
	MEM.io.in.writeAddress := EXBarrier.io.out.writeAddress
	MEM.io.in.rs2 := EXBarrier.io.out.rs2

	// MEM -> MEMBarrier -> WB
	MEMBarrier.io.in := MEM.io.out

	WB.io.in.ALUResult := MEMBarrier.io.out.ALUResult
	WB.io.in.DMEMData := MEMBarrier.io.out.DMEMData
	WB.io.in.controlSignals := MEMBarrier.io.out.controlSignals
	WB.io.in.writeAddress := MEMBarrier.io.out.writeAddress

	// WB -> ID (write to rd register (if regWrite))
	ID.io.in.RTWwriteData := WB.io.out.rdData
	ID.io.in.RTWwriteAddress := WB.io.out.writeAddress
	ID.io.in.RTWwriteEnable := WB.io.out.controlSignals.regWrite
	// === PIPELINE ===
	//==================


	//=======================
	// === BRANCH CONTROL ===
	// EX -> IF (jump/branch target, and if it should jump/branch)
	IF.io.in.shouldBranch := EX.io.out.shoudlBranch && !EX.io.out.shouldFreeze
	IF.io.in.branchTarget := EX.io.out.branchTarget
	// === BRANCH CONTROL ===
	//=======================


	//========================
	// === FORWARDING UNIT ===
	// WB+MEM -> EX
	EX.io.in.dataMEM := MEM.io.out.ALUResult
	EX.io.in.addressMEM := MEM.io.out.writeAddress
	EX.io.in.regWriteMEM := MEM.io.out.controlSignals.regWrite
	EX.io.in.isLoad := MEM.io.out.controlSignals.memRead
	EX.io.in.dataWB	:= WB.io.out.rdData
	EX.io.in.addressWB := WB.io.out.writeAddress
	EX.io.in.regWriteWB := WB.io.out.controlSignals.regWrite
	// === FORWARDING UNIT ===
	//========================


	//========================
	// === BARRIER CONTROL ===
	// EX -> IF, IFBarrier, IDBarrier
	IF.io.freeze := EX.io.out.shouldFreeze
	IFBarrier.io.freeze := EX.io.out.shouldFreeze
	IDBarrier.io.freeze := EX.io.out.shouldFreeze

	IFBarrier.io.bubble := EX.io.out.shouldBubble
	IDBarrier.io.bubble := EX.io.out.shouldBubble
	// === BARRIER CONTROL ===
	//========================
}
