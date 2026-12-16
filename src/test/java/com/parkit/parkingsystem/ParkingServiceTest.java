package com.parkit.parkingsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.parkit.parkingsystem.constants.ParkingType;
import com.parkit.parkingsystem.dao.ParkingSpotDAO;
import com.parkit.parkingsystem.dao.TicketDAO;
import com.parkit.parkingsystem.model.ParkingSpot;
import com.parkit.parkingsystem.model.Ticket;
import com.parkit.parkingsystem.service.ParkingService;
import com.parkit.parkingsystem.util.InputReaderUtil;

@ExtendWith(MockitoExtension.class)
public class ParkingServiceTest {

	private ParkingService parkingService;

	@Mock
	private InputReaderUtil inputReaderUtil;
	@Mock
	private ParkingSpotDAO parkingSpotDAO;
	@Mock
	private TicketDAO ticketDAO;

	@BeforeEach
	void setUpPerTest() {
		parkingService = new ParkingService(inputReaderUtil, parkingSpotDAO, ticketDAO);
	}

	@Test
	public void processExitingVehicleTest() throws Exception {

		// ARRANGE

		ParkingSpot parkingSpot = new ParkingSpot(1, ParkingType.CAR, false);
		Ticket ticket = new Ticket();
		ticket.setInTime(new Date(System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1)));
		ticket.setParkingSpot(parkingSpot);
		ticket.setVehicleRegNumber("ABCDEF");
		when(inputReaderUtil.readVehicleRegistrationNumber()).thenReturn("ABCDEF");
		when(ticketDAO.getTicket("ABCDEF")).thenReturn(ticket);
		when(ticketDAO.getNbTicket("ABCDEF")).thenReturn(1);
		when(ticketDAO.updateTicket(same(ticket))).thenReturn(true);
		// ACT

		parkingService.processExitingVehicle();

		// ASSERT

		// Vérification de l'état des objets métier
		assertTrue(parkingSpot.isAvailable());
		assertNotNull(ticket.getOutTime());
		assertEquals(1.50, ticket.getPrice(), 0.01);

		// Vérification des interactions avec les DAO
		verify(ticketDAO, times(1)).getTicket("ABCDEF");
		verify(ticketDAO, times(1)).getNbTicket("ABCDEF");
		verify(ticketDAO, times(1)).updateTicket(same(ticket));
		verify(parkingSpotDAO, times(1)).updateParking(same(parkingSpot));
	}

	@Test
	public void processIncomingCarTest() throws Exception {

		// ARRANGE
		// Configuration des paramètres de comportements des mocks
		stubIncomingVehicle(1, ParkingType.CAR, 1, "ABCDEF", 1);
		// ACT
		// Exécution de l'entrée du véhicule et capture de la sortie console
		// par l'intermédiaire de la méthode auxiliaire factorisée
		String capturedMessage = processIncomingVehicleAndCaptureOutput();
		// ASSERT
		// Vérification de l'absence d'annonce de remise
		assertFalse(capturedMessage.contains("remise de 5 %"),
				"Une remise de 5 % ne doit pas être annoncée à l'utilisateur occasionnel");
		// Capture du ticket
		Ticket capturedTicket = captureSavedTicket();
		// Transmission du ticket capturé et de la valeur attendue de l'immatriculation
		assertIncomingTicket(capturedTicket, "ABCDEF");
		// vérification de la place
		ParkingSpot capturedParkingSpot = capturedTicket.getParkingSpot();
		// Transmission de la place de parking capturée et des valeurs attendues du N°
		// de place et du type de véhicule
		assertOccupiedParkingSpot(capturedParkingSpot, 1, ParkingType.CAR);
		// Transmission de la place de parking capturée et des valeurs attendues du
		// type de véhicule et de la plaque d'immatriculation
		verifyIncomingInteractions(capturedParkingSpot, ParkingType.CAR, "ABCDEF");
	}

	@Test
	public void processIncomingRegularBikeTest() throws Exception {

		// ARRANGE
		stubIncomingVehicle(2, ParkingType.BIKE, 4, "XYZ123", 2);
		// ACT
		// Exécution de l'entrée du véhicule et capture de la sortie console
		// par l'intermédiaire de la méthode auxiliaire factorisée
		String capturedMessage = processIncomingVehicleAndCaptureOutput();
		// ASSERT
		// Vérification de la présence de la remise
		assertTrue(capturedMessage.contains("remise de 5 %"),
				"Une remise de 5 % doit être annoncée à l'utilisateur récurrent");
		// Récupération du ticket capturé
		Ticket capturedTicket = captureSavedTicket();
		// Transmission du ticket capturé et de la valeur attendue de l'immatriculation
		assertIncomingTicket(capturedTicket, "XYZ123");
		// vérification de la place
		ParkingSpot capturedParkingSpot = capturedTicket.getParkingSpot();
		// Transmission de la place de parking capturée et des valeurs attendues du N°
		// de place et du type de véhicule
		assertOccupiedParkingSpot(capturedParkingSpot, 4, ParkingType.BIKE);
		// Transmission de la place de parking capturée et des valeurs attendues du
		// type de véhicule et de la plaque d'immatriculation
		verifyIncomingInteractions(capturedParkingSpot, ParkingType.BIKE, "XYZ123");
	}

	private String processIncomingVehicleAndCaptureOutput() {
		PrintStream originalOut = System.out;
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		try (PrintStream printStream = new PrintStream(outputStream)) {
			System.setOut(printStream);
			parkingService.processIncomingVehicle();
		} finally {
			System.setOut(originalOut);
		}
		return (outputStream.toString());
	}

	private void stubIncomingVehicle(int selection, ParkingType parkingType, int parkingNumber,
			String vehicleRegistrationNumber, int nbTicket) throws Exception {
		when(inputReaderUtil.readSelection()).thenReturn(selection);
		when(parkingSpotDAO.getNextAvailableSlot(parkingType)).thenReturn(parkingNumber);
		when(inputReaderUtil.readVehicleRegistrationNumber()).thenReturn(vehicleRegistrationNumber);
		when(ticketDAO.getNbTicket(vehicleRegistrationNumber)).thenReturn(nbTicket);
	}

	private Ticket captureSavedTicket() {
		ArgumentCaptor<Ticket> ticketCaptor = ArgumentCaptor.forClass(Ticket.class);
		verify(ticketDAO, times(1)).saveTicket(ticketCaptor.capture());
		return ticketCaptor.getValue();
	}

	private void assertIncomingTicket(Ticket capturedTicket, String expectedVehicleRegNumber) {
		assertNotNull(capturedTicket);
		assertEquals(expectedVehicleRegNumber, capturedTicket.getVehicleRegNumber());
		assertEquals(0.0, capturedTicket.getPrice());
		assertNotNull(capturedTicket.getInTime());
		assertNull(capturedTicket.getOutTime());
		assertNotNull(capturedTicket.getParkingSpot());
	}

	private void assertOccupiedParkingSpot(ParkingSpot capturedParkingSpot, int expectedParkingSpotId,
			ParkingType expectedParkingType) {
		assertNotNull(capturedParkingSpot);
		assertEquals(expectedParkingSpotId, capturedParkingSpot.getId());
		assertEquals(expectedParkingType, capturedParkingSpot.getParkingType());
		assertFalse(capturedParkingSpot.isAvailable());
	}

	private void verifyIncomingInteractions(ParkingSpot capturedParkingSpot, ParkingType expectedParkingType,
			String expectedVehicleRegNumber) {
		verify(parkingSpotDAO, times(1)).getNextAvailableSlot(expectedParkingType);
		verify(parkingSpotDAO, times(1)).updateParking(same(capturedParkingSpot));
		verify(ticketDAO, times(1)).getNbTicket(expectedVehicleRegNumber);
	}
}