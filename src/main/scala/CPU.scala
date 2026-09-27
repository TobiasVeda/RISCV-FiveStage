package FiveStage

import chisel3._
import chisel3.core.Input
import chisel3.experimental.MultiIOModule
import chisel3.experimental._


class CPU extends MultiIOModule {

	val testHarness = IO(
		new Bundle {
			val setupSignals = Input(new SetupSignals)
			val testReadouts = Output(new TestReadouts)
			val regUpdates   = Output(new RegisterUpdates)
			val memUpdates   = Output(new MemUpdates)
			val currentPC    = Output(UInt(32.W))
		}
	)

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


	//===Setup. You should not change this code.=========
	IF.testHarness.IMEMsetup     := testHarness.setupSignals.IMEMsignals
	ID.testHarness.registerSetup := testHarness.setupSignals.registerSignals
	MEM.testHarness.DMEMsetup    := testHarness.setupSignals.DMEMsignals
	testHarness.testReadouts.registerRead := ID.testHarness.registerPeek
	testHarness.testReadouts.DMEMread     := MEM.testHarness.DMEMpeek
	//===spying stuff====================================
	testHarness.regUpdates := ID.testHarness.testUpdates
	testHarness.memUpdates := MEM.testHarness.testUpdates
	testHarness.currentPC  := IF.testHarness.PC
	//===================================================


	/**
	 TODO: Your code here
	 */
	// IF -> IFBarrier -> ID
	IFBarrier.io.in.PC := IF.io.out.PC
	IFBarrier.io.in.instruction := IF.io.out.instruction
	ID.io.in.instruction := IFBarrier.io.out.instruction
	ID.io.in.PC := IFBarrier.io.out.PC
	// writeEnable <- WB
	// writeData <- WB
	// writeAddress <- WB

	// ID -> IDBarrier -> EX
	IDBarrier.io.in.PC := ID.io.out.PC
	IDBarrier.io.in.branchType := ID.io.out.branchType
	IDBarrier.io.in.op1 := ID.io.out.op1
	IDBarrier.io.in.op2 := ID.io.out.op2
	IDBarrier.io.in.operation := ID.io.out.operation
	IDBarrier.io.in.controlSignals := ID.io.out.controlSignals
	IDBarrier.io.in.writeAddress := ID.io.out.writeAddress
	IDBarrier.io.in.rs2 := ID.io.out.rs2
	IDBarrier.io.in.immideate := ID.io.out.immideate
	EX.io.in.PC := IDBarrier.io.out.PC
	EX.io.in.branchType := IDBarrier.io.out.branchType
	EX.io.in.op1 := IDBarrier.io.out.op1
	EX.io.in.op2 := IDBarrier.io.out.op2
	EX.io.in.operation := IDBarrier.io.out.operation
	EX.io.in.controlSignals := IDBarrier.io.out.controlSignals
	EX.io.in.writeAddress := IDBarrier.io.out.writeAddress
	EX.io.in.rs2 := IDBarrier.io.out.rs2
	EX.io.in.immideate := IDBarrier.io.out.immideate

	// EX -> EXBarrier -> MEM
	EXBarrier.io.in.result := EX.io.out.result
	EXBarrier.io.in.controlSignals := EX.io.out.controlSignals
	EXBarrier.io.in.writeAddress := EX.io.out.writeAddress
	EXBarrier.io.in.rs2 := EX.io.out.rs2
	EXBarrier.io.in.branchTarget := EX.io.out.branchTarget	// goes to IF
	EXBarrier.io.in.shoudlBranch := EX.io.out.shoudlBranch	// goes to IF
	MEM.io.in.result := EXBarrier.io.out.result
	MEM.io.in.controlSignals := EXBarrier.io.out.controlSignals
	MEM.io.in.writeAddress := EXBarrier.io.out.writeAddress
	MEM.io.in.rs2 := EXBarrier.io.out.rs2

	// EXBarrier -> IF (jump/branch target, and if it should jump/branch)
	IF.io.in.shouldBranch := EXBarrier.io.out.shoudlBranch
	IF.io.in.branchTarget := EXBarrier.io.out.branchTarget

	// MEM -> MEMBarrier -> WB
	MEMBarrier.io.in.ALUResult := MEM.io.out.ALUResult
	MEMBarrier.io.in.DMEMData := MEM.io.out.DMEMData
	MEMBarrier.io.in.controlSignals := MEM.io.out.controlSignals
	MEMBarrier.io.in.writeAddress := MEM.io.out.writeAddress
	WB.io.in.ALUResult := MEMBarrier.io.out.ALUResult
	WB.io.in.DMEMData := MEMBarrier.io.out.DMEMData
	WB.io.in.controlSignals := MEMBarrier.io.out.controlSignals
	WB.io.in.writeAddress := MEMBarrier.io.out.writeAddress
	
	// WB -> ID (write to rd register (if regWrite))
	ID.io.in.writeData := WB.io.out.rdData
	ID.io.in.writeAddress := WB.io.out.writeAddress
	ID.io.in.writeEnable := WB.io.out.controlSignals.regWrite



}
