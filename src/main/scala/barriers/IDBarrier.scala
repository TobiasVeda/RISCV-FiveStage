package FiveStage

import chisel3._
import chisel3.core.Input
import chisel3.experimental.MultiIOModule
import chisel3.experimental._


class IDBarrier extends MultiIOModule {

	val io = IO(
		new Bundle {
			val in = new Bundle {
				val PC = Input(UInt(32.W))
				val branchType = Input(UInt(3.W))
				val op1 = Input(UInt(32.W))	// register or PC
				val op2 = Input(UInt(32.W))	// register or immediate
				val operation = Input(UInt(4.W))
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(32.W))
				val rs2 = Input(UInt(32.W)) // needed for SW in MEM
				val immideate = Input(UInt(32.W)) // needed to calculate branchTarget for branch instructions in EX
			}
			val out = new Bundle {
				val PC = Output(UInt(32.W))
				val branchType = Output(UInt(3.W))
				val op1 = Output(UInt(32.W))	// register or PC
				val op2 = Output(UInt(32.W))	// register or immediate
				val operation = Output(UInt(4.W))
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(32.W))
				val rs2 = Output(UInt(32.W)) // needed for SW in MEM
				val immideate = Output(UInt(32.W)) // needed to calculate branchTarget for branch instructions in EX
			}
		}
	)

	// delay by storing in register and connecting register to io.out
	// takes one cycle to access/update register
	val delayRegister = RegInit(0.U.asTypeOf(io.in))
	delayRegister := io.in
	io.out := delayRegister
}
