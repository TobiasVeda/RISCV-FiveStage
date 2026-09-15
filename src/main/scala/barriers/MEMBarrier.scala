package FiveStage

import chisel3._
import chisel3.core.Input
import chisel3.experimental.MultiIOModule
import chisel3.experimental._


class MEMBarrier extends MultiIOModule {

	val io = IO(
		new Bundle {
			val in = new Bundle {
				val ALUResult = Input(UInt(32.W))
				val DMEMData = Input(UInt(32.W))
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(32.W))
			}
			val out = new Bundle {
				val ALUResult = Output(UInt(32.W))
				val DMEMData = Output(UInt(32.W))
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(32.W))
			}
		}
	)

	// DMEM should be sent straight through, not via a register

	// delay by storing in register and connecting register to io.out
	// takes one cycle to access/update register
	val ALUResultDelayRegister = RegInit(0.U(32.W))
	val controlSignalDelayRegister = RegInit(0.U.asTypeOf(new ControlSignals))
	val writeAddressDelayRegister = RegInit(0.U(32.W))
	
	ALUResultDelayRegister := io.in.ALUResult
	controlSignalDelayRegister := io.in.controlSignals
	writeAddressDelayRegister := io.in.writeAddress
	
	io.out.ALUResult := ALUResultDelayRegister
	io.out.controlSignals := controlSignalDelayRegister
	io.out.writeAddress := writeAddressDelayRegister
	io.out.DMEMData := io.in.DMEMData	// 1 cycle access time, don't delay in barrier
}
