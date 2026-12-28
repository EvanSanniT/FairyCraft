cd /home/user/FairyCraft; export LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.6 
exec xvfb-run -a -s "-screen 0 ${FC_FILM_W:-1080}x${FC_FILM_H:-1920}x24" ./gradlew :neoforge:runFilmClient -x :neoforge:downloadAssets --no-daemon
