package FiveStage
import chisel3._
import chisel3.util._
import chisel3.experimental.MultiIOModule


class MemoryFetch() extends MultiIOModule {


	//===Don't touch the test harness====================
	val testHarness = IO(
		new Bundle {
			val DMEMsetup      = Input(new DMEMsetupSignals)
			val DMEMpeek       = Output(UInt(32.W))
			val testUpdates    = Output(new MemUpdates)
		})
	//===================================================

	val io = IO(
		new Bundle {
			val in = new Bundle {
				val result = Input(UInt(32.W))
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(32.W))
				val rs2 = Input(UInt(32.W)) // needed for SW
			}
			val out = new Bundle {
				val ALUResult = Output(UInt(32.W))
				val DMEMData = Output(UInt(32.W))	// needed for LW
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(32.W))
			}
		})

	// 1 cycle access time
	val DMEM = Module(new DMEM)


	//===Setup. You should not change this code==========
	DMEM.testHarness.setup  := testHarness.DMEMsetup
	testHarness.DMEMpeek    := DMEM.io.dataOut
	testHarness.testUpdates := DMEM.testHarness.testUpdates
	//===================================================

	/**
	 * Your code here.
	 */
	
	// For lw/sw, the ALU result is the memory address
	DMEM.io.dataAddress := io.in.result
	// always wire, as writing is protected by memWrite
	// Store Word is STYPE. Fuckass way to split up immediate.
	// in ITYPE, imm replaces funct7 and rs2, in STYPE it replaces funct7 and rd
	// sw rs2, imm(rs1)
	DMEM.io.writeEnable := io.in.controlSignals.memWrite	
	DMEM.io.dataIn := io.in.rs2
	
	io.out.ALUResult := io.in.result
	io.out.DMEMData := DMEM.io.dataOut // instruction is LW, data written to rd (result) should come from memory
	io.out.controlSignals := io.in.controlSignals
	io.out.writeAddress := io.in.writeAddress
}
