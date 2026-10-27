package FiveStage
import chisel3._
import chisel3.util._
import chisel3.experimental.MultiIOModule


class Writeback() extends MultiIOModule {
	
	val io = IO(
		new Bundle {
			val in = new Bundle {
				val ALUResult = Input(UInt(32.W))
				val DMEMData = Input(UInt(32.W))
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(5.W))
			}
			val out = new Bundle {
				val rdData = Output(UInt(32.W)) // also send to EX forwarding unit (RAW)
				val controlSignals = Output(new ControlSignals) // also send to EX forwarding unit (RAW)
				val writeAddress = Output(UInt(5.W)) // also send to EX forwarding unit (RAW)
			}
		}
	)

	// POTENTIALLY TODO: separate returnAddress and ALUResult, and mux what is sent to rd

	io.out.rdData := Mux(
		io.in.controlSignals.memRead,
		io.in.DMEMData,	// is LW, send data from DMEM to rd
		io.in.ALUResult	// send ALU result to rd
	)

	io.out.controlSignals := io.in.controlSignals
	io.out.writeAddress := io.in.writeAddress
}
