TARGET = serveur
SRC = multipleServerSocket.c

CLI_BUILD_DIR = build/cli-classes
SHARED_JAVA = \
	shared/src/main/java/projetandroid/shared/AttendanceStatus.java \
	shared/src/main/java/projetandroid/shared/Student.java \
	shared/src/main/java/projetandroid/shared/StudentDirectoryClient.java
CLI_JAVA = \
	cli/src/main/java/projetandroid/cli/ConsoleController.java \
	cli/src/main/java/projetandroid/cli/ConsoleApp.java \
	ClientConsole.java

CC = gcc
CFLAGS = -Wall
JAVA = javac

ifeq ($(OS),Windows_NT)
	SERVER_BIN = $(TARGET).exe
	SERVER_LIBS = -lws2_32
	RM = del /Q
	MKDIR = if not exist build mkdir build
	MKDIR_CLI = if not exist build\cli-classes mkdir build\cli-classes
else
	SERVER_BIN = $(TARGET)
	SERVER_LIBS =
	RM = rm -f
	MKDIR = mkdir -p build
	MKDIR_CLI = mkdir -p build/cli-classes
endif

all: server cli

server:
	$(MKDIR)
	$(CC) $(CFLAGS) $(SRC) $(SERVER_LIBS) -o build/$(SERVER_BIN)

cli:
	$(MKDIR_CLI)
	$(JAVA) -d $(CLI_BUILD_DIR) $(SHARED_JAVA) $(CLI_JAVA)

clean:
	-$(RM) build\$(SERVER_BIN)

re: clean all
