package com.magdrive_twist.momentum;

/** 무기 사이의 연계. 순서가 곧 패킷 번호다. */
public enum Crossover {
	CHIP_CARD(Weapon.CHIP, Weapon.CARD), CARD_CUBE(Weapon.CARD, Weapon.CUBE), CUBE_CHIP(Weapon.CUBE, Weapon.CHIP),
	YOYO_CHIP(Weapon.YOYO, Weapon.CHIP), YOYO_CARD(Weapon.YOYO, Weapon.CARD), CARD_YOYO(Weapon.CARD, Weapon.YOYO),
	BALISONG_CHIP(Weapon.BALISONG, Weapon.CHIP), BALISONG_CARD(Weapon.BALISONG, Weapon.CARD), YOYO_BALISONG(Weapon.YOYO, Weapon.BALISONG),
	PEN_BALISONG(Weapon.PEN, Weapon.BALISONG), BALISONG_PEN(Weapon.BALISONG, Weapon.PEN), PEN_CHIP(Weapon.PEN, Weapon.CHIP), PEN_CARD(Weapon.PEN, Weapon.CARD);

	public final Weapon from, to;

	Crossover(Weapon from, Weapon to) {
		this.from = from;
		this.to = to;
	}
}
