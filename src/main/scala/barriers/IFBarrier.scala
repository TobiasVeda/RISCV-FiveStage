package FiveStage

import chisel3._
import chisel3.core.Input
import chisel3.experimental.MultiIOModule
import chisel3.experimental._


class IFBarrier extends MultiIOModule {

	val io = IO(
		new Bundle {
			val freeze = Input(Bool())

			val in = new Bundle {
				val PC = Input(UInt(32.W))
				val instruction = Input(new Instruction)
			}
			val out = new Bundle {
				val PC = Output(UInt(32.W))
				val instruction = Output(new Instruction)
			}
		}
	)
	
	// delay by storing in register and connecting register to io.out
	// takes one cycle to access/update register
	val PCDelayRegister = RegInit(0.U(32.W))

	when(!io.freeze) {
		PCDelayRegister := io.in.PC
	}
	io.out.PC := PCDelayRegister

	val frozenPrev = RegNext(io.freeze)
	val stalledInstruction = RegInit(Instruction.NOP)
	stalledInstruction := io.in.instruction

	io.out.instruction := Mux(
		frozenPrev,
		stalledInstruction,
		io.in.instruction
	)

}
