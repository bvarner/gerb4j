# gerb4j - A specification conforming Gerber implementation in Java
Based on the [Ucamco gerber format](https://www.ucamco.com/en/guest/downloads/gerber-format) documentation.

## Why?!
In my recent dive into the world of at-home PCB manufacturing, I've found the quality of software a bit more than lacking.
Most of the projects I've come across are horribly incomplete, and what I consider unapproachable in complexity. 
Many of the open-source tools I've evaluated and worked with are cobbled together python modules of dubious quality and reliability.

Surely, if I took a methodical approach and tackled each small function set as a solution I could come up with something 
more robust, easier to maintain, and more approachable for other developers to help with. Right?

## Java?!
I've thought about this one pretty long and hard. I'd rather have _not_ used Java for this project, but...
* It's insanely common, highly portable, and can be embedded / linked from other languages pretty easily.
* It has first-class citizen GUI toolkits, 2d graphics (double precision) as part of the base class library

Sure, I could have used wxWidgets and OpenGL and... and... and... but if I just picked Java, there's what I needed.
For what I want out of this library and how I intend to use it, this is the right call.
