package io.github.remuriin.bookbound.core;

public record Rect(int x, int y, int width, int height) {
	public int right() {
		return this.x + this.width;
	}

	public int bottom() {
		return this.y + this.height;
	}

	public int centerX() {
		return this.x + this.width / 2;
	}

	public int centerY() {
		return this.y + this.height / 2;
	}

	public boolean contains(double px, double py) {
		return px >= this.x && px < this.right() && py >= this.y && py < this.bottom();
	}

	public boolean overlapsVertically(int top, int bottom) {
		return this.bottom() > top && this.y < bottom;
	}

	public boolean intersects(Rect other) {
		return this.right() > other.x
			&& this.x < other.right()
			&& this.bottom() > other.y
			&& this.y < other.bottom();
	}
}
