cmake_minimum_required(VERSION 3.22.1)

project(vodka_probe LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

add_library(vodka_probe SHARED vulkan_probe.cpp feasibility_probe.cpp)

target_compile_options(vodka_probe PRIVATE -Wall -Wextra)

find_library(log-lib log)
target_link_libraries(vodka_probe PRIVATE ${log-lib})

# Android 15+ devices may use 16 KB pages: align LOAD segments accordingly.
target_link_options(vodka_probe PRIVATE -Wl,-z,max-page-size=16384)
