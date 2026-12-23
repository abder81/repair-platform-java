package com.repair.app;

import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;

public class MainApplication {

	public static void main(String[] args) {
		// TODO Auto-generated method stub
		EntityManagerFactory emf =
			    Persistence.createEntityManagerFactory("RepairPU");
	}

}
