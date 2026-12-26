#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# A map of this computer for an application that a script starts. Without it the application shows the
# whole world, and every build would load it from the public tile server.
# Usage: local-map.sh <PNG file> <configuration folder of the application> <file for the log>
# Writes the settings of the map into that folder, and then gives that picture for every tile on
# 127.0.0.1:8099 until it is ended. It needs only the Perl that every Debian and Ubuntu has.
set -euo pipefail

picture=$1
config=$2
log=$3
address='http://127.0.0.1:8099/{z}/{x}/{y}.png'

mkdir -p "$config"
# The form of OwnMapStore: an id, the zoom levels, whether it may be without TLS, subdomains, attribution
# The first start is behind it, for otherwise there is no map yet
printf 'app.onboarding=DONE\nmap.baseMap=OWN\nmap.own=local\\n0-19\\ntrue\\n\\nMade up\n' >"$config/settings.properties"
(umask 077 && printf '{"map.own.address": "%s"}\n' "$address" >"$config/secrets.json")

# shellcheck disable=SC2016 # the variables are those of Perl
exec perl -MIO::Socket::INET -e '
    my ($picture, $log) = @ARGV;
    open(my $file, "<:raw", $picture) or die "$picture: $!";
    my $png = do { local $/; <$file> };
    open(my $asked, ">", $log) or die "$log: $!";
    $asked->autoflush(1);
    my $server = IO::Socket::INET->new(LocalAddr => "127.0.0.1", LocalPort => 8099, Listen => 16, ReuseAddr => 1)
        or die "port 8099: $!";
    while (my $client = $server->accept) {
        my $first = <$client> // "";
        while (my $line = <$client>) { last if $line =~ /^\r?$/ }
        print $asked $first;
        print $client "HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nCache-Control: max-age=86400\r\n",
            "Content-Length: ", length($png), "\r\nConnection: close\r\n\r\n", $png;
        close $client;
    }
' "$picture" "$log"
