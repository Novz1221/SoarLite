# SoarLite GL

OpenGL 3.3 edition for Minecraft 26.3, Java 25, Fabric Loader 0.20.1 and Fabric API. This edition uses native 26.3 networking without ViaFabricPlus. Existing GLFW key bindings reset to SDL defaults; reassign custom keys in settings. Select OpenGL before starting the client. Vulkan is unsupported. Built from [Eatgrapes/SoarClient-fork](https://github.com/Eatgrapes/SoarClient-fork/tree/8353766ae81b7f7419f2e41f44cd34b566f4da8a) under MIT. Run `bash gradlew build` in this checkout. Original project notes follow.

## SoarClient-Fork
- This is not an official SoarClient repository
- If you want to see the original Soar repository, please go to the [SoarClient repo](https://www.github.com/Soar-Client/SoarClient) 
- it is a SoarClient's fork 
- We will add more Modules and support

# License
- **When you use this client, it will automatically be considered as your agreement to the MIT License**
- **If you want to use this client to record videos or make modifications, please include a link to the source repository**
  
# Update stopped(I guess)

## Build Instructions 

### Prerequisites 

- **Java 25** or higher
- **Git** (for cloning the repository

## Build Commands 
#### Linux/macOS:
```bash
# Clone the repository  
git clone https://github.com/Eatgrapes/SoarClient-fork.git  
cd SoarClient-fork  
  
# Grant execute permission  
chmod +x gradlew  
  
# Build the project  
./gradlew build
```
#### Windows:
```bash
# Clone the repository  
git clone https://github.com/Eatgrapes/SoarClient-fork.git  
cd SoarClient-fork  
  
# Build the project  
gradlew.bat build
```
### Build Output 

After building, the JAR files will be located in the **build/libs/** directory 


