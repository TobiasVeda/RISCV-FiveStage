package FiveStage

import chisel3._
import chisel3.core.Input
import chisel3.experimental.MultiIOModule
import chisel3.experimental._


class IDBarrier extends MultiIOModule {

	val io = IO(
		new Bundle {
			val freeze = Input(Bool())
			val bubble = Input(Bool())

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
			}
			val out = new Bundle {
				val branchType = Output(UInt(3.W))
				val operation = Output(UInt(4.W))	// operation to be performed
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(5.W)) // rd
				val op1Select = Output(Bool())
				val op2Select = Output(Bool())
				val rs1 = Output(UInt(32.W))
				val rs2 = Output(UInt(32.W))
				val rs1Address = Output(UInt(5.W))
				val rs2Address = Output(UInt(5.W))
				val PC = Output(UInt(32.W))
				val immediate = Output(UInt(32.W))
			}
		}
	)

	// delay by storing in register and connecting register to io.out
	// takes one cycle to access/update register

	val nop = Wire(chiselTypeOf(io.in))
	nop.branchType := branchType.DC
	nop.operation := ALUOps.DC
	nop.controlSignals := ControlSignals.nop
	nop.writeAddress := 0.U
	nop.op1Select := false.B
	nop.op2Select := false.B
	nop.rs1 := 0.U
	nop.rs2 := 0.U
	nop.rs1Address := 0.U
	nop.rs2Address := 0.U
	nop.PC := 0.U
	nop.immediate := 0.U

	val delayRegister = RegInit(nop.asUInt())

	when(io.bubble) { // send bubble/nop
		delayRegister := nop.asUInt()
	}.elsewhen(!io.freeze) { // update pipeline register when not freezing/stalling
		delayRegister := io.in.asUInt
	}

	io.out := delayRegister.asTypeOf(io.out)
}
